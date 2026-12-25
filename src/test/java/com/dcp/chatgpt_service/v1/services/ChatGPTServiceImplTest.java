package com.dcp.chatgpt_service.v1.services;

import com.dcp.chatgpt_service.v1.OpenAiExamples;
import com.dcp.chatgpt_service.v1.config.ChatGPTProperties;
import com.dcp.chatgpt_service.v1.models.image.ImageRequest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestTemplate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/**
 * Intent: sending a message sends a request OpenAI accepts, and replies carry the right creation time.
 */
public class ChatGPTServiceImplTest {

	private MockRestServiceServer openAi;
	private ChatGPTServiceImpl chatGPTServiceImpl;

	@BeforeEach
	public void setUp() {
		RestTemplate restTemplate = new RestTemplate();
		openAi = MockRestServiceServer.bindTo(restTemplate).build();
		chatGPTServiceImpl = new ChatGPTServiceImpl(new ChatGPTProperties(), new ChatGPTRestClient(restTemplate));
	}

	@Test
	public void testSendMessage() {
		openAi.expect(requestTo("https://api.openai.com/v1/chat/completions"))
			.andExpect(content().json("""
				{
				  "model": "gpt-5.6-terra",
				  "messages": [{"role": "user", "content": "Say hello"}],
				  "max_completion_tokens": 500,
				  "temperature": 1.0,
				  "top_p": 1.0,
				  "reasoning_effort": "none"
				}
				""", true))
			.andRespond(withSuccess(OpenAiExamples.CHAT_COMPLETION, MediaType.APPLICATION_JSON));

		assertEquals("Hello! How can I assist you today?", chatGPTServiceImpl.sendMessage("Say hello"));
	}

	@Test
	public void imageResponseKeepsCreatedAsUnixSeconds() {
		openAi.expect(requestTo("https://api.openai.com/v1/images/generations"))
			.andRespond(withSuccess(OpenAiExamples.IMAGE, MediaType.APPLICATION_JSON));

		ImageRequest imageRequest = new ImageRequest("gpt-image-2.6-flare", "A cute baby sea otter", null, null, null, null);

		assertEquals(1713833628L, chatGPTServiceImpl.generateImageResponse(imageRequest).getCreated());
	}
}
