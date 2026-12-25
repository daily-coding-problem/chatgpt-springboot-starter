package com.dcp.chatgpt_service.v1.models.chat;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Getter;

/**
 * OpenAI takes and sends lower-case roles. The aliases keep callers that send the constant names working.
 */
@Getter
public enum ChatRole {
	@JsonProperty("system") @JsonAlias("SYSTEM")
	SYSTEM("system"),
	@JsonProperty("user") @JsonAlias("USER")
	USER("user"),
	@JsonProperty("assistant") @JsonAlias("ASSISTANT")
	ASSISTANT("assistant");

	private final String role;

	ChatRole(String role) {
		this.role = role;
	}
}
