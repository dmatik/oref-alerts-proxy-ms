package com.dmatik.orefalerts;

import com.dmatik.orefalerts.controller.OrefAlertsController;
import com.dmatik.orefalerts.entity.CurrentAlert;
import com.dmatik.orefalerts.entity.CurrentAlertResponse;
import com.dmatik.orefalerts.service.OrefAlertsService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.web.client.ExpectedCount;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.util.ResourceUtils;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

@SpringBootTest
@ContextConfiguration(classes = SpringTestConfig.class)
public class CurrentAlertTest {

    @Autowired
    private OrefAlertsService orefAlertsService;

    @Autowired
    private OrefAlertsController orefAlertsController;

    @Autowired
    @Qualifier("restClientBuilder")
    private RestClient.Builder restClientBuilder;

    private MockRestServiceServer mockServer;

    @BeforeEach
    public void init() {

        mockServer = MockRestServiceServer.createServer(restClientBuilder);
    }


    @Test
    public void currentAlert_successfulFlow() throws URISyntaxException, IOException {

        // External REST URL to be mocked
        String url = "https://www.oref.org.il/warningMessages/alert/Alerts.json";
        //String url = "https://8bd02e38-21e7-4516-9f12-4f124fd9ce1e.mock.pstmn.io/redalert";
        String mockPath = "src/test/mocks/alerts.json";

        // Create expected object
        List<String> data = List.of("סעד", "אשדוד - יא,יב,טו,יז,מרינה");
        CurrentAlertResponse currResponseExpected =
                new CurrentAlertResponse(
                        true,
                        new CurrentAlert(
                                "132944072580000000",
                                "1",
                                "ירי טילים ורקטות",
                                data,
                                "היכנסו למרחב המוגן"
                        )
                );

        // Read Mock from file
        Path path = ResourceUtils.getFile(mockPath).toPath();
        String currMock = Files.readString(path, StandardCharsets.UTF_8);

        mockServer.expect(ExpectedCount.once(),
                requestTo(url))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/156.0.0.0 Safari/537.36"))
                .andExpect(header("referer", "https://www.oref.org.il/heb/alerts-history"))
                .andExpect(header("X-Requested-With", "XMLHttpRequest"))
                .andRespond(withStatus(HttpStatus.OK)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(currMock)
                );

        // Executing and asserting
        CurrentAlertResponse currentAlertResponse = orefAlertsService.getCurrentAlert();
        mockServer.verify();
        Assertions.assertEquals(currResponseExpected, currentAlertResponse);
    }

    @Test
    public void currentAlert_emptyResponse() throws URISyntaxException {

        // External REST URL to be mocked
        String url = "https://www.oref.org.il/warningMessages/alert/Alerts.json";
        //String url = "https://8bd02e38-21e7-4516-9f12-4f124fd9ce1e.mock.pstmn.io/redalert";

        // Create expected object
        CurrentAlertResponse currResponseExpected =
                new CurrentAlertResponse(
                        false,
                        new CurrentAlert(
                                "",
                                "",
                                "",
                                null,
                                ""
                        )
                );

        mockServer.expect(ExpectedCount.once(),
                requestTo(url))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.OK)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("")
                );

        // Executing and asserting
        CurrentAlertResponse currentAlertResponse = orefAlertsService.getCurrentAlert();
        mockServer.verify();
        Assertions.assertEquals(currResponseExpected, currentAlertResponse);
    }

    @Test
    public void  currentAlert_httpNotFound() throws URISyntaxException {

        // External REST URL to be mocked
        String url = "https://www.oref.org.il/warningMessages/alert/Alerts.json";
        //String url = "https://8bd02e38-21e7-4516-9f12-4f124fd9ce1e.mock.pstmn.io/redalert";

        // Create expected object
        CurrentAlertResponse currResponseExpected =
                new CurrentAlertResponse(
                        false,
                        new CurrentAlert(
                                "",
                                "",
                                "",
                                null,
                                ""
                        )
                );

        this.mockServer
                .expect(ExpectedCount.once(), requestTo(url))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        // Executing and asserting
        CurrentAlertResponse currentAlertResponse = orefAlertsService.getCurrentAlert();
        this.mockServer.verify();
        Assertions.assertEquals(currResponseExpected, currentAlertResponse);
    }

    @Test
    public void  currentAlert_httpServerError() throws URISyntaxException {

        // External REST URL to be mocked
        String url = "https://www.oref.org.il/warningMessages/alert/Alerts.json";
        //String url = "https://8bd02e38-21e7-4516-9f12-4f124fd9ce1e.mock.pstmn.io/redalert";

        // Create expected object
        CurrentAlertResponse currResponseExpected =
                new CurrentAlertResponse(
                        false,
                        new CurrentAlert(
                                "",
                                "",
                                "",
                                null,
                                ""
                        )
                );

        this.mockServer
                .expect(ExpectedCount.once(), requestTo(url))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        // Executing and asserting
        CurrentAlertResponse currentAlertResponse = orefAlertsService.getCurrentAlert();
        this.mockServer.verify();
        Assertions.assertEquals(currResponseExpected, currentAlertResponse);
    }

    @Test
    public void currentAlert_controllerSuccessfulFlow() throws URISyntaxException, IOException {

        // External REST URL to be mocked
        String url = "https://www.oref.org.il/warningMessages/alert/Alerts.json";
        //String url = "https://8bd02e38-21e7-4516-9f12-4f124fd9ce1e.mock.pstmn.io/redalert";
        String mockPath = "src/test/mocks/alerts.json";

        // Create expected object
        List<String> data = List.of("סעד", "אשדוד - יא,יב,טו,יז,מרינה");
        CurrentAlertResponse currResponseExpected =
                new CurrentAlertResponse(
                        true,
                        new CurrentAlert(
                                "132944072580000000",
                                "1",
                                "ירי טילים ורקטות",
                                data,
                                "היכנסו למרחב המוגן"
                        )
                );


        // Read Mock from file
        Path path = ResourceUtils.getFile(mockPath).toPath();
        String currMock = Files.readString(path, StandardCharsets.UTF_8);

        mockServer.expect(ExpectedCount.once(),
                requestTo(new URI(url)))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.OK)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(currMock)
                );

        // Executing and asserting
        CurrentAlertResponse currentAlertResponse = orefAlertsController.getCurrentAlert();
        mockServer.verify();
        Assertions.assertEquals(currResponseExpected, currentAlertResponse);
    }

    @Test
    public void currentAlert_wrongJsonStructure() throws URISyntaxException {
        String url = "https://www.oref.org.il/warningMessages/alert/Alerts.json";
        CurrentAlertResponse expected = new CurrentAlertResponse(false, new CurrentAlert("", "", "", null, ""));

        mockServer.expect(ExpectedCount.once(), requestTo(url))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.OK)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{\"unexpected\":\"structure\"}"));

        CurrentAlertResponse actual = orefAlertsService.getCurrentAlert();
        mockServer.verify();
        Assertions.assertEquals(expected, actual);
    }

    @Test
    public void currentAlert_malformedJson() throws URISyntaxException {
        String url = "https://www.oref.org.il/warningMessages/alert/Alerts.json";
        CurrentAlertResponse expected = new CurrentAlertResponse(false, new CurrentAlert("", "", "", null, ""));

        mockServer.expect(ExpectedCount.once(), requestTo(url))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.OK)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body("{malformed json"));

        CurrentAlertResponse actual = orefAlertsService.getCurrentAlert();
        mockServer.verify();
        Assertions.assertEquals(expected, actual);
    }

    @Test
    public void currentAlert_dirtyBomAndTextPlainContentType() throws URISyntaxException, IOException {
        String url = "https://www.oref.org.il/warningMessages/alert/Alerts.json";
        Path path = ResourceUtils.getFile("src/test/mocks/alerts.json").toPath();
        String dirtyMock = "\uFEFF\r\n\t" + Files.readString(path, StandardCharsets.UTF_8);

        CurrentAlertResponse expected = new CurrentAlertResponse(
                true,
                new CurrentAlert(
                        "132944072580000000",
                        "1",
                        "ירי טילים ורקטות",
                        List.of("סעד", "אשדוד - יא,יב,טו,יז,מרינה"),
                        "היכנסו למרחב המוגן"
                )
        );

        mockServer.expect(ExpectedCount.once(), requestTo(url))
                .andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.OK)
                        .contentType(MediaType.TEXT_PLAIN)
                        .body(dirtyMock));

        CurrentAlertResponse actual = orefAlertsService.getCurrentAlert();
        mockServer.verify();
        Assertions.assertEquals(expected, actual);
    }
}
