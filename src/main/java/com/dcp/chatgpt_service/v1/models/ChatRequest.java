package com.dcp.chatgpt_service.v1.models;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

/**
 * A completion-shaped request, sent to OpenAI as a chat completion because no current model serves the completions endpoint.
 * The prompt becomes one user message. suffix, logprobs, echo and best_of have no chat equivalent and are not sent.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ChatRequest {
	private String model;

	private String prompt;

	@JsonProperty("max_tokens")
	private Integer maxTokens;

	private Double temperature;

	@JsonProperty("top_p")
	private Double topP;

	private String suffix;

	private Integer n;

	private Boolean stream;

	private Integer logprobs;

	private Boolean echo;

	private String stop;

	@JsonProperty("presence_penalty")
	private Double presencePenalty;

	@JsonProperty("frequency_penalty")
	private Double frequencyPenalty;

	@JsonProperty("best_of")
	private Integer bestOf;

	@JsonProperty("logit_bias")
	private Map<String, Integer> logitBias;

	private String user;

	/**
	 * Omitted when empty, because the values a model accepts differ: some refuse "none", older ones refuse the field.
	 */
	@JsonProperty("reasoning_effort")
	@JsonInclude(JsonInclude.Include.NON_EMPTY)
	private String reasoningEffort;

	public ChatRequest(String model, String prompt, Integer maxTokens, Double temperature, Double topP) {
		this.model = model;
		this.prompt = prompt;
		this.maxTokens = maxTokens;
		this.temperature = temperature;
		this.topP = topP;
	}
}
