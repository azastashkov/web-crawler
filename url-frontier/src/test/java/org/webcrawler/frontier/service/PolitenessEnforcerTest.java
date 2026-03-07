package org.webcrawler.frontier.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PolitenessEnforcerTest {

    @Test
    void shouldAllowFirstAccess() {
        var enforcer = new PolitenessEnforcer(1000);

        assertThat(enforcer.canAccess("example.com")).isTrue();
    }

    @Test
    void shouldBlockRecentAccess() {
        var enforcer = new PolitenessEnforcer(1000);

        enforcer.recordAccess("example.com");

        assertThat(enforcer.canAccess("example.com")).isFalse();
    }

    @Test
    void shouldAllowDifferentHosts() {
        var enforcer = new PolitenessEnforcer(1000);

        enforcer.recordAccess("example.com");

        assertThat(enforcer.canAccess("other.com")).isTrue();
    }

    @Test
    void shouldAllowAfterDelay() throws InterruptedException {
        var enforcer = new PolitenessEnforcer(50);

        enforcer.recordAccess("example.com");
        assertThat(enforcer.canAccess("example.com")).isFalse();

        Thread.sleep(60);
        assertThat(enforcer.canAccess("example.com")).isTrue();
    }
}
