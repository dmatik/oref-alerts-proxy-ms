package com.dmatik.orefalerts;

import com.dmatik.orefalerts.service.CurrentAlertHttpRequestInterceptor;
import com.dmatik.orefalerts.service.HistoryHttpRequestInterceptor;
import com.dmatik.orefalerts.service.ServiceErrorHandler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Collections;

@SpringBootApplication
public class OrefAlertsServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(OrefAlertsServiceApplication.class, args);
	}

	/**
	 * The read timeout covers the whole call, from connecting to the end of the body.
	 * Keep it below the 30 seconds that the README tells Home Assistant to wait.
	 */
	@Bean
	public ClientHttpRequestFactory orefRequestFactory(@Value("${oref.timeout.connect:5s}") Duration connectTimeout,
													   @Value("${oref.timeout.read:10s}") Duration readTimeout) {
		HttpClient httpClient = HttpClient.newBuilder().connectTimeout(connectTimeout).build();
		JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
		requestFactory.setReadTimeout(readTimeout);
		return requestFactory;
	}

	@Bean
	public RestClient.Builder restClientBuilder(CurrentAlertHttpRequestInterceptor interceptor,
												ClientHttpRequestFactory orefRequestFactory) {
		return RestClient.builder()
				.requestFactory(orefRequestFactory)
				.defaultStatusHandler(HttpStatusCode::isError, new ServiceErrorHandler())
				.configureMessageConverters(converters -> converters
						.disableDefaults()
						.addCustomConverter(anyTypeJsonConverter()))
				.requestInterceptor(interceptor);
	}

	@Bean
	public RestClient.Builder restClientHistoryBuilder(HistoryHttpRequestInterceptor interceptor,
													   ClientHttpRequestFactory orefRequestFactory) {
		return RestClient.builder()
				.requestFactory(orefRequestFactory)
				.defaultStatusHandler(HttpStatusCode::isError, new ServiceErrorHandler())
				.configureMessageConverters(converters -> converters
						.disableDefaults()
						.addCustomConverter(anyTypeJsonConverter()))
				.requestInterceptor(interceptor);
	}

	/** Oref does not always label its JSON as JSON, so the content type is ignored. */
	private static JacksonJsonHttpMessageConverter anyTypeJsonConverter() {
		JacksonJsonHttpMessageConverter converter = new JacksonJsonHttpMessageConverter();
		converter.setSupportedMediaTypes(Collections.singletonList(MediaType.ALL));
		return converter;
	}

}
