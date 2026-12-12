package com.ras.service;

import com.ras.config.CacheConfig;
import com.ras.config.RasProperties;
import com.ras.dto.PasswordChangeRequest;
import com.ras.dto.RadiusUserCreateRequest;
import com.ras.dto.RadiusUserResponse;
import com.ras.dto.UserAttributeResponse;
import com.ras.dto.UserGroupResponse;
import com.ras.entity.RadCheck;
import com.ras.entity.RadUserGroup;
import com.ras.entity.RadiusOperator;
import com.ras.exception.ConflictException;
import com.ras.exception.ResourceNotFoundException;
import com.ras.repository.RadCheckRepository;
import com.ras.repository.RadReplyRepository;
import com.ras.repository.RadUserGroupRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * The "RADIUS user" aggregate. FreeRADIUS has no users table: a user is the
 * set of rows sharing a username across radcheck, radreply and radusergroup.
 * This service manages that set as a unit, and is the only place where
 * passwords are written (always hashed).
 */
@Service
@Transactional(readOnly = true)
public class RadiusUserService {

    private static final Logger log = LoggerFactory.getLogger(RadiusUserService.class);

    private final RadCheckRepository checkRepository;
    private final RadReplyRepository replyRepository;
    private final RadUserGroupRepository userGroupRepository;
    private final RadiusPasswordHasher hasher;
    private final RasProperties.Radius settings;

    public RadiusUserService(RadCheckRepository checkRepository, RadReplyRepository replyRepository,
                             RadUserGroupRepository userGroupRepository, RadiusPasswordHasher hasher,
                             RasProperties properties) {
        this.checkRepository = checkRepository;
        this.replyRepository = replyRepository;
        this.userGroupRepository = userGroupRepository;
        this.hasher = hasher;
        this.settings = properties.radius();
    }

    public Page<String> searchUsernames(String query, Pageable pageable) {
        return checkRepository.findDistinctUsernames(query == null ? "" : query.trim(), pageable);
    }

    public long countUsers() {
        return checkRepository.countDistinctUsernames();
    }

    public RadiusUserResponse get(String username) {
        List<RadCheck> checks = checkRepository.findByUsernameOrderByIdAsc(username);
        if (checks.isEmpty()) {
            throw new ResourceNotFoundException("User", username);
        }
        List<String> passwordAttributes = checks.stream()
                .map(RadCheck::getAttribute)
                .filter(RadiusAttributes::isPasswordAttribute)
                .toList();
        List<UserAttributeResponse> checkRows = checks.stream().map(AttributeMapper::toResponse).toList();
        List<UserAttributeResponse> replyRows = replyRepository.findByUsernameOrderByIdAsc(username).stream()
                .map(AttributeMapper::toResponse).toList();
        List<UserGroupResponse> groups = userGroupRepository.findByUsernameOrderByPriorityAsc(username).stream()
                .map(UserGroupResponse::from).toList();
        return new RadiusUserResponse(username, passwordAttributes, checkRows, replyRows, groups);
    }

    @Transactional
    @Caching(evict = {
            @CacheEvict(cacheNames = CacheConfig.GROUPS, allEntries = true),
            @CacheEvict(cacheNames = CacheConfig.GROUP_NAMES, allEntries = true)})
    public RadiusUserResponse create(RadiusUserCreateRequest request) {
        if (checkRepository.existsByUsername(request.username())) {
            throw new ConflictException("User " + request.username() + " already exists");
        }
        writePassword(request.username(), request.password(), request.scheme(), request.ntHash());

        if (request.groups() != null) {
            int priority = 1;
            // LinkedHashSet: keep the caller's order (= priority) but drop duplicates.
            for (String group : new LinkedHashSet<>(request.groups())) {
                userGroupRepository.save(new RadUserGroup(request.username(), group, priority++));
            }
        }
        log.info("RADIUS user created username={}", request.username());
        return get(request.username());
    }

    @Transactional
    public RadiusUserResponse changePassword(String username, PasswordChangeRequest request) {
        if (!checkRepository.existsByUsername(username)) {
            throw new ResourceNotFoundException("User", username);
        }
        writePassword(username, request.password(), request.scheme(), request.ntHash());
        log.info("RADIUS password changed username={}", username);
        return get(username);
    }

    /** Removes the user from radcheck, radreply and radusergroup. Accounting history is kept. */
    @Transactional
    @Caching(evict = {
            @CacheEvict(cacheNames = CacheConfig.GROUPS, allEntries = true),
            @CacheEvict(cacheNames = CacheConfig.GROUP_NAMES, allEntries = true)})
    public void delete(String username) {
        int removed = checkRepository.deleteAllByUsername(username);
        if (removed == 0) {
            throw new ResourceNotFoundException("User", username);
        }
        replyRepository.deleteAllByUsername(username);
        userGroupRepository.deleteAllByUsername(username);
        log.info("RADIUS user deleted username={}", username);
    }

    /**
     * Replaces all password attributes of the user with freshly salted hashes.
     *
     * <p>Old password rows of <em>any</em> type are removed first. Leaving, for
     * example, an old NT-Password next to a new Crypt-Password would let the
     * old password keep working over MS-CHAP.</p>
     *
     * <p>Every row uses {@code :=} so it lands in the control list as the
     * "known good" password and overrides anything set by a group.</p>
     */
    private void writePassword(String username, String password, PasswordScheme requestedScheme, Boolean ntHash) {
        PasswordScheme scheme = requestedScheme != null ? requestedScheme : settings.defaultScheme();
        boolean addNt = ntHash != null ? ntHash : settings.ntHashByDefault();

        Set<PasswordScheme> schemes = new LinkedHashSet<>();
        schemes.add(scheme);
        if (addNt) {
            schemes.add(PasswordScheme.NT_PASSWORD);
        }

        checkRepository.deleteByUsernameAndAttributeIn(username, RadiusAttributes.passwordAttributeNames());

        List<RadCheck> rows = new ArrayList<>();
        for (PasswordScheme s : schemes) {
            RadiusPasswordHasher.HashedPassword hashed = hasher.hash(password, s);
            rows.add(new RadCheck(username, hashed.attribute(), RadiusOperator.SET, hashed.value()));
        }
        checkRepository.saveAll(rows);
    }
}
