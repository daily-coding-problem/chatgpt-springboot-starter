package com.dcp.chatgpt_service.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.RestTemplate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Intent: callers without permission cannot make the service spend the owner's OpenAI key. ChatGPTRoutesTest shows that
 * a caller with the token is served. The "test" profile is active so that exempting it from the check fails here.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = "DCP_SERVICE_TOKEN=made-up-service-token")
class ServiceTokenTest {

	@Autowired
	private MockMvc service;

	@Autowired
	private RestTemplate restTemplate;

	/** With no request expected, a call to OpenAI fails the test and never leaves the computer. */
	@BeforeEach
	void expectNoCallToOpenAi() {
		MockRestServiceServer.bindTo(restTemplate).build();
	}

	@ParameterizedTest
	@CsvSource(delimiter = '|', textBlock = """
		sendMessage      | text/plain       | Say hello
		sendChatRequest  | application/json | {"model": "gpt-6.2-sol", "prompt": "Say hello"}
		multiChat        | application/json | [{"role": "user", "content": "Hi"}]
		multiChatRequest | application/json | {"model": "gpt-6.2-sol", "messages": [{"role": "user", "content": "Hi"}]}
		generateImage    | text/plain       | A cute baby sea otter
		generateImages?prompt=otter&n=1&size=LARGE&format=BASE64 | text/plain | ''
		""")
	void everyRouteRefusesACallerWithoutTheToken(String route, String type, String body) throws Exception {
		service.perform(post("/api/v1/chatgpt/" + route).contentType(type).content(body))
			.andExpect(status().isUnauthorized());
	}

	@ParameterizedTest
	@ValueSource(strings = {"Bearer wrong", "Bearer", "Bearer ", "made-up-service-token", "Basic made-up-service-token",
		"Bearer made-up-service-toke", "Bearer made-up-service-token2", "Bearer MADE-UP-SERVICE-TOKEN"})
	void anythingButTheTokenIsRefused(String authorization) throws Exception {
		service.perform(post("/api/v1/chatgpt/sendMessage").contentType("text/plain").content("Say hello")
				.header("Authorization", authorization))
			.andExpect(status().isUnauthorized());
	}
}
