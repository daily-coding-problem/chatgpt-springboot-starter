package com.dcp.chatgpt_service.v1.services;

import com.dcp.chatgpt_service.v1.config.ChatGPTProperties;
import com.dcp.chatgpt_service.v1.config.ImageProperties;
import com.dcp.chatgpt_service.v1.models.ChatRequest;
import com.dcp.chatgpt_service.v1.models.ChatResponse;
import com.dcp.chatgpt_service.v1.models.Choice;
import com.dcp.chatgpt_service.v1.models.chat.ChatRole;
import com.dcp.chatgpt_service.v1.models.chat.MultiChatMessage;
import com.dcp.chatgpt_service.v1.models.chat.MultiChatRequest;
import com.dcp.chatgpt_service.v1.models.chat.MultiChatResponse;
import com.dcp.chatgpt_service.v1.models.chat.MultiResponseChoice;
import com.dcp.chatgpt_service.v1.models.image.ImageData;
import com.dcp.chatgpt_service.v1.models.image.ImageFormat;
import com.dcp.chatgpt_service.v1.models.image.ImageRequest;
import com.dcp.chatgpt_service.v1.models.image.ImageResponse;
import com.dcp.chatgpt_service.v1.models.image.ImageSize;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

@Slf4j
@Service
public class ChatGPTServiceImpl implements ChatGPTService {

	private final ChatGPTProperties chatgptProperties;
	private final ChatGPTRestClient chatGPTRestClient;
	private final String authorization;

	public ChatGPTServiceImpl(@Qualifier("chatGPTProperties") ChatGPTProperties chatgptProperties, ChatGPTRestClient chatGPTRestClient) {
		this.chatgptProperties = chatgptProperties;
		this.chatGPTRestClient = chatGPTRestClient;
		this.authorization = "Bearer " + chatgptProperties.getApiKey();
	}

	@Override
	public String sendMessage(String message) {
		ChatRequest chatRequest = new ChatRequest(chatgptProperties.getModel(), message, chatgptProperties.getMaxTokens(), chatgptProperties.getTemperature(), chatgptProperties.getTopP());
		chatRequest.setReasoningEffort(chatgptProperties.getReasoningEffort());
		ChatResponse chatResponse = this.sendChatRequest(chatRequest);

		return chatResponse.getChoices().getFirst().getText();
	}

	@Override
	public ChatResponse sendChatRequest(ChatRequest chatRequest) {
		return toChatResponse(this.getResponse(toMultiChatRequest(chatRequest), MultiChatResponse.class, chatgptProperties.getUrl()));
	}

	@Override
	public String multiChat(List<MultiChatMessage> messages) {
		MultiChatRequest multiChatRequest = new MultiChatRequest(chatgptProperties.getMulti().getModel(), messages, chatgptProperties.getMulti().getMaxTokens(), chatgptProperties.getMulti().getTemperature(), chatgptProperties.getMulti().getTopP());
		multiChatRequest.setReasoningEffort(chatgptProperties.getMulti().getReasoningEffort());
		MultiChatResponse multiChatResponse = this.multiChatRequest(multiChatRequest);

		return multiChatResponse.getChoices().getFirst().getMessage().getContent();
	}

	@Override
	public MultiChatResponse multiChatRequest(MultiChatRequest multiChatRequest) {
		return this.getResponse(multiChatRequest, MultiChatResponse.class, chatgptProperties.getMulti().getUrl());
	}

	@Override
	public String generateImage(String prompt, String quality) {
		ImageRequest imageRequest = this.newImageRequest(prompt, null, null, quality);
		ImageResponse imageResponse = this.generateImageResponse(imageRequest);

		return imageResponse.getData().getFirst().getB64Json();
	}

	@Override
	public List<String> generateImage(String prompt, Integer n, ImageSize size, ImageFormat format, String quality) {
		ImageRequest imageRequest = this.newImageRequest(prompt, n, size.getSize(), quality);
		ImageResponse imageResponse = this.generateImageResponse(imageRequest);

		return imageResponse.getData().stream().map(ImageData::getB64Json).toList();
	}

	@Override
	public ImageResponse generateImageResponse(ImageRequest imageRequest) {
		return this.getResponse(imageRequest, ImageResponse.class, chatgptProperties.getImage().getUrl());
	}

	private ImageRequest newImageRequest(String prompt, Integer n, String size, String quality) {
		ImageProperties image = chatgptProperties.getImage();

		return new ImageRequest(image.getModel(), prompt, n, size, StringUtils.hasText(quality) ? quality : image.getQuality(), null);
	}

	private static MultiChatRequest toMultiChatRequest(ChatRequest chatRequest) {
		List<MultiChatMessage> messages = List.of(new MultiChatMessage(ChatRole.USER, chatRequest.getPrompt()));
		MultiChatRequest multiChatRequest = new MultiChatRequest(chatRequest.getModel(), messages, chatRequest.getMaxTokens(), chatRequest.getTemperature(), chatRequest.getTopP());
		multiChatRequest.setN(chatRequest.getN());
		multiChatRequest.setStream(chatRequest.getStream());
		multiChatRequest.setStop(chatRequest.getStop());
		multiChatRequest.setPresencePenalty(chatRequest.getPresencePenalty());
		multiChatRequest.setFrequencyPenalty(chatRequest.getFrequencyPenalty());
		multiChatRequest.setLogitBias(chatRequest.getLogitBias());
		multiChatRequest.setUser(chatRequest.getUser());
		multiChatRequest.setReasoningEffort(chatRequest.getReasoningEffort());

		return multiChatRequest;
	}

	private static ChatResponse toChatResponse(MultiChatResponse multiChatResponse) {
		ChatResponse chatResponse = new ChatResponse();
		chatResponse.setId(multiChatResponse.getId());
		chatResponse.setObject(multiChatResponse.getObject());
		chatResponse.setCreated(multiChatResponse.getCreated());
		chatResponse.setModel(multiChatResponse.getModel());
		chatResponse.setChoices(multiChatResponse.getChoices().stream().map(ChatGPTServiceImpl::toChoice).toList());
		chatResponse.setUsage(multiChatResponse.getUsage());

		return chatResponse;
	}

	private static Choice toChoice(MultiResponseChoice multiResponseChoice) {
		Choice choice = new Choice();
		choice.setText(multiResponseChoice.getMessage().getContent());
		choice.setIndex(multiResponseChoice.getIndex());
		choice.setFinishReason(multiResponseChoice.getFinishReason());

		return choice;
	}

	private <T> T getResponse(Object request, Class<T> responseType, String url) {
		HttpEntity<?> httpEntity = new HttpEntity<>(request, chatGPTRestClient.createHeaders(authorization));

		return chatGPTRestClient.postForEntity(url, httpEntity, responseType);
	}
}
