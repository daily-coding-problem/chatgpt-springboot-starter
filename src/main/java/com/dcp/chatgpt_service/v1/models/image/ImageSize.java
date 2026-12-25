package com.dcp.chatgpt_service.v1.models.image;

import lombok.Getter;

/**
 * OpenAI's current image models refuse fewer than 655,360 pixels, which rules out 256x256 and 512x512.
 */
@Getter
public enum ImageSize {
	LARGE("1024x1024");

	private final String size;

	ImageSize(String size) {
		this.size = size;
	}
}
