package com.ras.service;

import com.ras.config.CacheConfig;
import com.ras.dto.UserGroupRequest;
import com.ras.dto.UserGroupResponse;
import com.ras.entity.RadUserGroup;
import com.ras.dto.ValidationPatterns;
import com.ras.exception.ConflictException;
import com.ras.exception.InvalidRadiusDataException;
import com.ras.exception.ResourceNotFoundException;
import com.ras.repository.RadUserGroupRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Caching;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** CRUD on radusergroup (user-to-group mappings). */
@Service
@Transactional(readOnly = true)
public class UserGroupService {

    private final RadUserGroupRepository repository;

    public UserGroupService(RadUserGroupRepository repository) {
        this.repository = repository;
    }

    public Page<UserGroupResponse> search(String query, Pageable pageable) {
        String q = query == null ? "" : query.trim();
        return repository.findByUsernameContainingIgnoreCaseOrGroupnameContainingIgnoreCase(q, q, pageable)
                .map(UserGroupResponse::from);
    }

    public UserGroupResponse get(Long id) {
        return UserGroupResponse.from(find(id));
    }

    @Transactional
    @Caching(evict = {
            @CacheEvict(cacheNames = CacheConfig.GROUPS, allEntries = true),
            @CacheEvict(cacheNames = CacheConfig.GROUP_NAMES, allEntries = true)})
    public UserGroupResponse create(UserGroupRequest r) {
        validateNames(r);
        if (repository.existsByUsernameAndGroupname(r.username(), r.groupname())) {
            throw new ConflictException(r.username() + " is already a member of " + r.groupname());
        }
        return UserGroupResponse.from(repository.save(new RadUserGroup(r.username(), r.groupname(), r.priority())));
    }

    @Transactional
    @Caching(evict = {
            @CacheEvict(cacheNames = CacheConfig.GROUPS, allEntries = true),
            @CacheEvict(cacheNames = CacheConfig.GROUP_NAMES, allEntries = true)})
    public UserGroupResponse update(Long id, UserGroupRequest r) {
        validateNames(r);
        RadUserGroup row = find(id);
        boolean membershipChanged = !row.getUsername().equals(r.username()) || !row.getGroupname().equals(r.groupname());
        if (membershipChanged && repository.existsByUsernameAndGroupname(r.username(), r.groupname())) {
            throw new ConflictException(r.username() + " is already a member of " + r.groupname());
        }
        row.setUsername(r.username());
        row.setGroupname(r.groupname());
        row.setPriority(r.priority());
        return UserGroupResponse.from(row);
    }

    @Transactional
    @Caching(evict = {
            @CacheEvict(cacheNames = CacheConfig.GROUPS, allEntries = true),
            @CacheEvict(cacheNames = CacheConfig.GROUP_NAMES, allEntries = true)})
    public void delete(Long id) {
        repository.delete(find(id));
    }

    /** Web forms reach this service without the API's Bean Validation, so re-check the names here. */
    private static void validateNames(UserGroupRequest r) {
        if (r.username() == null || !r.username().matches(ValidationPatterns.USERNAME)) {
            throw new InvalidRadiusDataException("username", "Invalid username");
        }
        if (r.groupname() == null || !r.groupname().matches(ValidationPatterns.GROUPNAME)) {
            throw new InvalidRadiusDataException("groupname", "Invalid group name (letters, digits and . _ + : - only)");
        }
    }

    private RadUserGroup find(Long id) {
        return repository.findById(id).orElseThrow(() -> new ResourceNotFoundException("radusergroup", id));
    }
}
