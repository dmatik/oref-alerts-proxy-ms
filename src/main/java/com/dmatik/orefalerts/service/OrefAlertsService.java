package com.dmatik.orefalerts.service;

import com.dmatik.orefalerts.entity.CurrentAlert;
import com.dmatik.orefalerts.entity.CurrentAlertResponse;
import com.dmatik.orefalerts.entity.HistoryItem;
import com.dmatik.orefalerts.entity.HistoryResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import java.util.Objects;
import java.util.function.Function;

@Service
public class OrefAlertsService {

    private static final Logger log = LoggerFactory.getLogger(OrefAlertsService.class);

    @Autowired
    @Qualifier("restClientBuilder")
    private RestClient.Builder restClientBuilder;

    @Autowired
    @Qualifier("restClientHistoryBuilder")
    private RestClient.Builder restClientHistoryBuilder;

    static final String URL_CURRENT_ALERT = "https://www.oref.org.il/warningMessages/alert/Alerts.json";
    static final String URL_CURRENT_ALERT_MOCK = "http://10.0.0.30:48080/oref_alerts/alert";
    //static final String URL_HISTORY = "https://www.oref.org.il//Shared/Ajax/GetAlarmsHistory.aspx?lang=he&mode=1";
    static final String URL_HISTORY = "https://www.oref.org.il/warningMessages/alert/History/AlertsHistory.json";
    static final String URL_HISTORY_MOCK = "http://10.0.0.30:48080/oref_alerts/history";
    static final String URL_CURRENT_ALERT_MOCK_WRONG = "http://10.0.0.30:48080/gen_json";
    static final String URL_CURRENT_ALERT_MOCK_BAD_JSON = "http://10.0.0.30:48080/bad_json";

    @Value("${oref.url.current:" + URL_CURRENT_ALERT + "}")
    private String currentAlertUrl = URL_CURRENT_ALERT;

    @Value("${oref.url.history:" + URL_HISTORY + "}")
    private String historyUrl = URL_HISTORY;

    private Function<String, String> envProvider = System::getenv;

    OrefAlertsService() {
    }

    OrefAlertsService(RestClient.Builder restClientBuilder,
                      RestClient.Builder restClientHistoryBuilder,
                      Function<String, String> envProvider) {
        this.restClientBuilder = restClientBuilder;
        this.restClientHistoryBuilder = restClientHistoryBuilder;
        this.envProvider = envProvider;
    }

    static final String HEADER_USER_AGENT_KEY = "User-Agent";
    static final String HEADER_USER_AGENT_VALUE = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/156.0.0.0 Safari/537.36";
    static final String HEADER_REFERER_KEY = "referer";
    static final String HEADER_REFERER_VALUE = "https://www.oref.org.il/heb/alerts-history";
    static final String HEADER_X_REQUESTED_WITH_KEY = "X-Requested-With";
    static final String HEADER_X_REQUESTED_WITH_VALUE = "XMLHttpRequest";

    public CurrentAlertResponse getCurrentAlert() throws URISyntaxException {

        CurrentAlertResponse response;

        // Check ENV VAR for Test Mode
        String currentAlertTestModeEnv = envProvider.apply("CURRENT_ALERT_TEST_MODE");
        if ( null != currentAlertTestModeEnv &&
                ( currentAlertTestModeEnv.equals("TRUE") || currentAlertTestModeEnv.equals("true") ) ) {

            // Test Mode data object
            String currentAlertTestModeLocationEnv = envProvider.apply("CURRENT_ALERT_TEST_MODE_LOC");
            List<String> data = List.of(Objects.requireNonNullElse(currentAlertTestModeLocationEnv, ""));

            // Test Mode response object
            response = new CurrentAlertResponse(true,
                    new CurrentAlert("133043790410000000",
                            "1",
                            "ירי רקטות וטילים",
                            data,
                            "היכנסו למרחב המוגן ושהו בו 10 דקות"));

            log.info("Current Alert: Running in Test Mode");
            log.info(response.toString());
            return response;
        }

        response = new CurrentAlertResponse(false, new CurrentAlert("","","", null,""));

        URI url = new URI(currentAlertUrl);

        // Check ENV VAR for Mock
        String currentAlertMockEnv = envProvider.apply("CURRENT_ALERT_MOCK");
        if (null != currentAlertMockEnv) {
            if ( currentAlertMockEnv.equals("TRUE") || currentAlertMockEnv.equals("true") ) {
                url = new URI(URL_CURRENT_ALERT_MOCK);
                log.info("Current Alert: Calling positive MOCK service");
            }
            if ( currentAlertMockEnv.equals("WRONG") || currentAlertMockEnv.equals("wrong") ) {
                url = new URI(URL_CURRENT_ALERT_MOCK_WRONG);
                log.info("Current Alert: Calling negative MOCK service with wrong JSON structure");
            }
            if ( currentAlertMockEnv.equals("BAD") || currentAlertMockEnv.equals("bad") ) {
                url = new URI(URL_CURRENT_ALERT_MOCK_BAD_JSON);
                log.info("Current Alert: Calling negative MOCK service with bad JSON");
            }
        }

        // Pikud HaOref call
        CurrentAlert current;

        try {
            current = restClientBuilder.build()
                    .get()
                    .uri(url)
                    .headers(httpHeaders -> {
                        httpHeaders.set(HEADER_USER_AGENT_KEY, HEADER_USER_AGENT_VALUE);
                        httpHeaders.set(HEADER_REFERER_KEY, HEADER_REFERER_VALUE);
                        httpHeaders.set(HEADER_X_REQUESTED_WITH_KEY, HEADER_X_REQUESTED_WITH_VALUE);
                    })
                    .retrieve()
                    .body(CurrentAlert.class);
        } catch (RestClientException e) {
            log.debug(e.getMessage());
            return response;
        } catch (Exception e) {
            log.error(e.getMessage());
            return response;
        }

        if (null != current) {
            if (null != current.title() && current.title().equals("EMPTY_RESPONSE")) {
                // Empty response
                log.debug("Empty response. No alert.");
            } else if ( null == current.id() ) {
                // Wrong JSON structure
                log.error("Wrong JSON Response structure");
                log.info(response.toString());
            } else {
                // Correct JSON structure
                response = new CurrentAlertResponse(true, current);
                log.debug(current.toString());
            }
        }

        if ( response.alert() ) {
            log.info(response.toString());
        }

        return response;
    }

    public HistoryResponse getHistory() throws URISyntaxException {

        HistoryResponse response;

        // Check ENV VAR for Test Mode
        String historyTestModeEnv = envProvider.apply("HISTORY_TEST_MODE");
        if ( null != historyTestModeEnv &&
                ( historyTestModeEnv.equals("TRUE") || historyTestModeEnv.equals("true") ) ) {

            // Test mode history object
            List<HistoryItem> history = List.of(
                    new HistoryItem("2024-07-03 17:26:48", "ירי רקטות וטילים", "תל אביב", 1),
                    new HistoryItem("2024-07-03 17:26:48", "ירי רקטות וטילים", "ניו יורק", 1),
                    new HistoryItem("2024-07-03 17:26:48", "ירי רקטות וטילים", "מוסקוה", 1)
            );

            // Test mode response object
            response = new HistoryResponse(history);

            log.info("History: Running in Test Mode");
            log.info(response.toString());
            return response;
        }

        // Empty history object
        response = new HistoryResponse(List.of());

        URI url = new URI(historyUrl);

        // Check ENV VAR for Mock
        String historyMockEnv = envProvider.apply("HISTORY_MOCK");
        if (null != historyMockEnv) {
            if (historyMockEnv.equals("TRUE") || historyMockEnv.equals("true")) {
                url = new URI(URL_HISTORY_MOCK);
                log.info("History: Calling positive MOCK service");
            }
        }

        // Pikud HaOref call
        HistoryItem[] historyItems;
        try {
            historyItems = restClientHistoryBuilder.build()
                    .get()
                    .uri(url)
                    .headers(httpHeaders -> {
                        httpHeaders.set(HEADER_USER_AGENT_KEY, HEADER_USER_AGENT_VALUE);
                        httpHeaders.set(HEADER_REFERER_KEY, HEADER_REFERER_VALUE);
                        httpHeaders.set(HEADER_X_REQUESTED_WITH_KEY, HEADER_X_REQUESTED_WITH_VALUE);
                    })
                    .retrieve()
                    .body(HistoryItem[].class);
        } catch (RestClientException e) {
            log.debug(e.getMessage());
            return response;
        } catch (Exception e) {
            log.error(e.getMessage());
            return response;
        }

        if (null != historyItems && historyItems.length > 0) {
            response = new HistoryResponse(List.of(historyItems));
            log.info(response.toString());
        } else {
            log.debug(response.toString());
        }

        return response;
    }

}
