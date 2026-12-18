package com.dmatik.orefalerts;

import com.dmatik.orefalerts.service.CurrentAlertHttpRequestInterceptor;
import com.dmatik.orefalerts.service.HistoryHttpRequestInterceptor;
import com.dmatik.orefalerts.service.ServiceErrorHandler;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.web.client.RestClient;

import java.util.Collections;

@SpringBootApplication
public class OrefAlertsServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(OrefAlertsServiceApplication.class, args);
	}

	@Bean
	public RestClient.Builder restClientBuilder(CurrentAlertHttpRequestInterceptor interceptor) {
		JacksonJsonHttpMessageConverter converter = new JacksonJsonHttpMessageConverter();
		converter.setSupportedMediaTypes(Collections.singletonList(MediaType.ALL));

		return RestClient.builder()
				.defaultStatusHandler(HttpStatusCode::isError, new ServiceErrorHandler())
				.configureMessageConverters(converters -> converters
						.disableDefaults()
						.addCustomConverter(converter))
				.requestInterceptor(interceptor);
	}

	@Bean
	public RestClient.Builder restClientHistoryBuilder(HistoryHttpRequestInterceptor interceptor) {
		return RestClient.builder()
				.defaultStatusHandler(HttpStatusCode::isError, new ServiceErrorHandler())
				.requestInterceptor(interceptor);
	}

}
