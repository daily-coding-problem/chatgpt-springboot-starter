package com.dcp.chatgpt_service.v1;

/**
 * The example responses in OpenAI's API reference, read on 2026-12-25. The reference prints "..." as the image data.
 */
public final class OpenAiExamples {

	/** https://developers.openai.com/api/reference/resources/chat/subresources/completions/methods/create */
	public static final String CHAT_COMPLETION = """
		{
		  "id": "chatcmpl-B9MBs8CjcvOU2jLn4n570S5qMJKcT",
		  "object": "chat.completion",
		  "created": 1741569952,
		  "model": "gpt-6.2-sol",
		  "choices": [
		    {
		      "index": 0,
		      "message": {
		        "role": "assistant",
		        "content": "Hello! How can I assist you today?",
		        "refusal": null,
		        "annotations": []
		      },
		      "logprobs": null,
		      "finish_reason": "stop"
		    }
		  ],
		  "usage": {
		    "prompt_tokens": 19,
		    "completion_tokens": 10,
		    "total_tokens": 29,
		    "prompt_tokens_details": {
		      "cached_tokens": 0,
		      "audio_tokens": 0
		    },
		    "completion_tokens_details": {
		      "reasoning_tokens": 0,
		      "audio_tokens": 0,
		      "accepted_prediction_tokens": 0,
		      "rejected_prediction_tokens": 0
		    }
		  },
		  "service_tier": "default"
		}
		""";

	/** https://developers.openai.com/api/reference/resources/images/methods/generate */
	public static final String IMAGE = """
		{
		  "created": 1713833628,
		  "data": [
		    {
		      "b64_json": "..."
		    }
		  ],
		  "usage": {
		    "total_tokens": 100,
		    "input_tokens": 50,
		    "output_tokens": 50,
		    "input_tokens_details": {
		      "text_tokens": 10,
		      "image_tokens": 40
		    }
		  }
		}
		""";

	private OpenAiExamples() {
	}
}
