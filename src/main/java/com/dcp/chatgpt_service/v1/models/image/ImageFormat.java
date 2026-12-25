package com.dcp.chatgpt_service.v1.models.image;

import lombok.Getter;

/**
 * OpenAI's current image models return base64 data only, never a URL.
 */
@Getter
public enum ImageFormat {
	BASE64("b64_json");

	private final String format;

	ImageFormat(String format) {
		this.format = format;
	}
}
