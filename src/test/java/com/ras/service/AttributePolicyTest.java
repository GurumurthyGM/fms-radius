package com.ras.service;

import com.ras.config.RasProperties;
import com.ras.entity.RadiusOperator;
import com.ras.exception.InvalidRadiusDataException;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AttributePolicyTest {

    private final AttributePolicy policy = new AttributePolicy(new RasProperties(
            new RasProperties.Radius(PasswordScheme.SSHA2_512, false, 5000, false),
            new RasProperties.Admin("admin", null)));

    @Test
    void rejectsCleartextPasswordInRadcheck() {
        assertThatThrownBy(() -> policy.validateCheck("Cleartext-Password", RadiusOperator.SET))
                .isInstanceOf(InvalidRadiusDataException.class);
    }

    @Test
    void passwordAttributesRequireSetOperator() {
        assertThatThrownBy(() -> policy.validateCheck("Crypt-Password", RadiusOperator.COMPARE_EQUAL))
                .isInstanceOf(InvalidRadiusDataException.class);
        assertThatCode(() -> policy.validateCheck("Crypt-Password", RadiusOperator.SET)).doesNotThrowAnyException();
    }

    @Test
    void passwordNeverAllowedInReplyTables() {
        assertThatThrownBy(() -> policy.validateReply("NT-Password"))
                .isInstanceOf(InvalidRadiusDataException.class);
        assertThatCode(() -> policy.validateReply("Framed-IP-Address")).doesNotThrowAnyException();
    }

    @Test
    void operatorSymbolsRoundTrip() {
        for (RadiusOperator op : RadiusOperator.values()) {
            assertThatCode(() -> policy.operator(op.symbol())).doesNotThrowAnyException();
        }
        assertThatThrownBy(() -> policy.operator("=>")).isInstanceOf(InvalidRadiusDataException.class);
    }
}
