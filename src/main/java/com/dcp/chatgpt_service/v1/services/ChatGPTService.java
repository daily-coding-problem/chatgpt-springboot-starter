package com.dcp.chatgpt_service.v1.services;

import com.dcp.chatgpt_service.v1.models.ChatRequest;
import com.dcp.chatgpt_service.v1.models.ChatResponse;
import com.dcp.chatgpt_service.v1.models.chat.MultiChatMessage;
import com.dcp.chatgpt_service.v1.models.chat.MultiChatRequest;
import com.dcp.chatgpt_service.v1.models.chat.MultiChatResponse;
import com.dcp.chatgpt_service.v1.models.image.ImageFormat;
import com.dcp.chatgpt_service.v1.models.image.ImageRequest;
import com.dcp.chatgpt_service.v1.models.image.ImageResponse;
import com.dcp.chatgpt_service.v1.models.image.ImageSize;

import java.util.List;

public interface ChatGPTService {
	String sendMessage(String message);

	ChatResponse sendChatRequest(ChatRequest request);

	String multiChat(List<MultiChatMessage> messages);

	MultiChatResponse multiChatRequest(MultiChatRequest multiChatRequest);

	/**
	 * @param prompt  A text description of the desired image. The maximum length is 32000 characters.
	 * @param quality One of OpenAI's image quality values, or null for the configured one.
	 * @return the generated image as base64 data
	 */
	String generateImage(String prompt, String quality);

	/**
	 * @param prompt  A text description of the desired image(s). The maximum length is 32000 characters.
	 * @param n       The number of images to generate. Must be between 1 and 10.
	 * @param size    The size of the generated images. Must be ImageSize.LARGE("1024x1024").
	 * @param format  The format in which the generated images are returned. Must be ImageFormat.BASE64("b64_json").
	 * @param quality One of OpenAI's image quality values, or null for the configured one.
	 * @return the generated images as base64 data
	 */
	List<String> generateImage(String prompt, Integer n, ImageSize size, ImageFormat format, String quality);

	ImageResponse generateImageResponse(ImageRequest imageRequest);
}
