package com.example.demo;

import com.example.demo.repository.PaymentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class DemoApplicationTests {

    @Autowired
    private PaymentRepository paymentRepository;

    @Test
    void contextLoads() {
    }

    @Test
    @Transactional
    void paymentAdvisoryLockAcceptsBigintApartmentId() {
        assertThat(paymentRepository.lockForApartment(Long.MAX_VALUE)).isEqualTo(1);
    }
}
