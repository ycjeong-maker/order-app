package com.study.orderconsumer.chaos;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class ConsumerChaosTest {

    @Test
    void 실패율_0이면_절대_실패하지_않는다() {
        ConsumerChaos chaos = new ConsumerChaos(0, 0);
        for (int i = 0; i < 100; i++) {
            assertThatCode(() -> chaos.maybeFail(1L)).doesNotThrowAnyException();
        }
    }

    @Test
    void 실패율_1이면_항상_실패한다() {
        ConsumerChaos chaos = new ConsumerChaos(0, 1.0);
        assertThatThrownBy(() -> chaos.maybeFail(1L)).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void 범위를_벗어난_설정은_거부한다() {
        ConsumerChaos chaos = new ConsumerChaos(0, 0);
        assertThatThrownBy(() -> chaos.update(-1, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> chaos.update(0, 1.5)).isInstanceOf(IllegalArgumentException.class);
    }
}
