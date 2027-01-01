package com.dcp.chatgpt_service.v1.controllers;

import com.dcp.chatgpt_service.v1.OpenAiExamples;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.web.ServerProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.MockMvcBuilderCustomizer;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.test.web.client.RequestMatcher;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.result.MockMvcResultMatchers;
import org.springframework.web.client.RestTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Intent: with the key variable that .env.example documents, sending a message, continuing a chat and making an image
 * each send a request OpenAI accepts, and replies carry the right creation time.
 */
@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(locations = "file:.env.example", properties = "DCP_SERVICE_TOKEN=made-up-service-token")
public class ChatGPTRoutesTest {

	@TestConfiguration
	static class PermittedCaller {
		@Bean
		MockMvcBuilderCustomizer sendsTheServiceToken() {
			return service -> service.defaultRequest(post("/").header("Authorization", "Bearer made-up-service-token"));
		}
	}

	@Autowired
	private MockMvc service;

	@Autowired
	private RestTemplate restTemplate;

	@Autowired
	private ServerProperties serverProperties;

	private MockRestServiceServer openAi;

	@BeforeEach
	public void setUp() {
		openAi = MockRestServiceServer.bindTo(restTemplate).build();
	}

	@AfterEach
	public void everyExpectedRequestWasSent() {
		openAi.verify();
	}

	@Test
	public void theKeyInTheDocumentedVariableIsSentToOpenAi() throws Exception {
		openAi.expect(header("Authorization", "Bearer your_openai_api_key_here"))
			.andRespond(withSuccess(OpenAiExamples.CHAT_COMPLETION, MediaType.APPLICATION_JSON));

		service.perform(post("/api/v1/chatgpt/sendMessage").contentType(MediaType.TEXT_PLAIN).content("Say hello"))
			.andExpect(status().isOk());
	}

	@Test
	public void sendChatRequestSendsEveryFieldChatCompletionsHas() throws Exception {
		expectChat("""
			{
			  "model": "gpt-6.2-sol",
			  "messages": [{"role": "user", "content": "Say hello"}],
			  "max_completion_tokens": 50,
			  "n": 2,
			  "stop": "END",
			  "presence_penalty": 0.5,
			  "frequency_penalty": 0.25,
			  "logit_bias": {"50256": -100},
			  "user": "reader-1"
			}
			""");

		service.perform(post("/api/v1/chatgpt/sendChatRequest").contentType(MediaType.APPLICATION_JSON).content("""
				{
				  "model": "gpt-6.2-sol",
				  "prompt": "Say hello",
				  "max_tokens": 50,
				  "n": 2,
				  "stop": "END",
				  "presence_penalty": 0.5,
				  "frequency_penalty": 0.25,
				  "logit_bias": {"50256": -100},
				  "user": "reader-1"
				}
				"""))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.created").value(1741569952))
			.andExpect(jsonPath("$.choices[0].text").value("Hello! How can I assist you today?"))
			.andExpect(jsonPath("$.choices[0].finish_reason").value("stop"))
			.andExpect(jsonPath("$.usage.total_tokens").value(29));
	}

	@Test
	public void multiChatSendsLowerCaseRolesAndReadsTheReply() throws Exception {
		expectChat("""
			{
			  "model": "gpt-5.6-terra",
			  "messages": [
			    {"role": "system", "content": "Be brief"},
			    {"role": "user", "content": "Hi"},
			    {"role": "assistant", "content": "Hello"},
			    {"role": "user", "content": "And you?"}
			  ],
			  "max_completion_tokens": 500,
			  "temperature": 1.0,
			  "top_p": 1.0,
			  "reasoning_effort": "none"
			}
			""");

		service.perform(post("/api/v1/chatgpt/multiChat").contentType(MediaType.APPLICATION_JSON).content("""
				[
				  {"role": "SYSTEM", "content": "Be brief"},
				  {"role": "USER", "content": "Hi"},
				  {"role": "ASSISTANT", "content": "Hello"},
				  {"role": "user", "content": "And you?"}
				]
				"""))
			.andExpect(status().isOk())
			.andExpect(MockMvcResultMatchers.content().string("Hello! How can I assist you today?"));
	}

	@ParameterizedTest
	@CsvSource({"max_tokens", "max_completion_tokens"})
	public void multiChatRequestSendsTheLimitUnderEitherName(String limitName) throws Exception {
		expectChat("""
			{
			  "model": "gpt-6.2-sol",
			  "messages": [{"role": "user", "content": "Hi"}],
			  "max_completion_tokens": 50
			}
			""");

		service.perform(post("/api/v1/chatgpt/multiChatRequest").contentType(MediaType.APPLICATION_JSON).content("""
				{"model": "gpt-6.2-sol", "messages": [{"role": "USER", "content": "Hi"}], "%s": 50}
				""".formatted(limitName)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.created").value(1741569952))
			.andExpect(jsonPath("$.choices[0].message.content").value("Hello! How can I assist you today?"));
	}

	@Test
	public void generateImageAsksForLowQualityWhenTheCallerNamesNone() throws Exception {
		expectImage("""
			{"model": "gpt-image-2.6-flare", "prompt": "A cute baby sea otter", "quality": "low"}
			""");

		service.perform(post("/api/v1/chatgpt/generateImage").contentType(MediaType.TEXT_PLAIN).content("A cute baby sea otter"))
			.andExpect(status().isOk())
			.andExpect(MockMvcResultMatchers.content().string("..."));
	}

	@Test
	public void generateImagePassesOnTheQualityTheCallerNames() throws Exception {
		expectImage("""
			{"model": "gpt-image-2.6-flare", "prompt": "A cute baby sea otter", "quality": "high"}
			""");

		service.perform(post("/api/v1/chatgpt/generateImage?quality=high").contentType(MediaType.TEXT_PLAIN).content("A cute baby sea otter"))
			.andExpect(status().isOk());
	}

	@ParameterizedTest
	@CsvSource({"'', low", "&quality=medium, medium"})
	public void generateImagesSendsTheNumberSizeAndQuality(String qualityParameter, String quality) throws Exception {
		expectImage("""
			{"model": "gpt-image-2.6-flare", "prompt": "otter", "n": 1, "size": "1024x1024", "quality": "%s"}
			""".formatted(quality));

		service.perform(post("/api/v1/chatgpt/generateImages?prompt=otter&n=1&size=LARGE&format=BASE64" + qualityParameter))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$[0]").value("..."));
	}

	/** With no request expected, a call to OpenAI fails the test instead of answering 400. */
	@ParameterizedTest
	@CsvSource({"LARGE, URL", "SMALL, BASE64", "MEDIUM, BASE64"})
	public void generateImagesRefusesWhatTheImageModelDoesNotOffer(String size, String format) throws Exception {
		service.perform(post("/api/v1/chatgpt/generateImages?prompt=otter&n=1&size=" + size + "&format=" + format))
			.andExpect(status().isBadRequest());
	}

	@Test
	public void theServiceAnswersOnlyOnItsOwnComputerByDefault() {
		assertThat(serverProperties.getAddress().isLoopbackAddress()).isTrue();
	}

	private void expectChat(String body) {
		expect("https://api.openai.com/v1/chat/completions", content().json(body, true), OpenAiExamples.CHAT_COMPLETION);
	}

	private void expectImage(String body) {
		expect("https://api.openai.com/v1/images/generations", content().json(body, true), OpenAiExamples.IMAGE);
	}

	private void expect(String url, RequestMatcher body, String response) {
		openAi.expect(requestTo(url)).andExpect(body).andRespond(withSuccess(response, MediaType.APPLICATION_JSON));
	}
}
