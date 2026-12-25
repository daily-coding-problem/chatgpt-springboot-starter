package com.dcp.chatgpt_service.v1.models;

import lombok.Getter;

@Getter
public enum Models {
	CHAT("gpt-5.6-terra"),
	IMAGE("gpt-image-2.6-flare");

	private final String model;

	Models(String model) {
		this.model = model;
	}
}
