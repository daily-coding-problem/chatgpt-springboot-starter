package com.dcp.chatgpt_service.config;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.RestTemplate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Intent: an owner who copies .env.example and sets only the OpenAI key has a service that refuses everyone, as that
 * file says.
 */
@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource("file:.env.example")
class UnsetServiceTokenTest {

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
	@ValueSource(strings = {"Bearer ", "Bearer", "Bearer null", "Bearer your_openai_api_key_here"})
	void everyCallerIsRefused(String authorization) throws Exception {
		service.perform(post("/api/v1/chatgpt/sendMessage").contentType("text/plain").content("Say hello")
				.header("Authorization", authorization))
			.andExpect(status().isUnauthorized());
	}
}
