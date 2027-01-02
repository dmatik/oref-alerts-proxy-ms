package com.dmatik.orefalerts;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import com.dmatik.orefalerts.service.OrefAlertsService;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ContextConfiguration;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@ContextConfiguration(classes = SpringTestConfig.class)
public class LogLevelTest {

    @Test
    void serviceLogLevel_noOverride_isError() {
        Logger logger = (Logger) LoggerFactory.getLogger(OrefAlertsService.class);

        assertEquals(Level.ERROR, logger.getEffectiveLevel());
    }
}
