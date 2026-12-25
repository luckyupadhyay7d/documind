//package com.springai.chat.dto;
//
//public record ChatResponse(
//        String answer
//) {
//}


package com.springai.chat.dto;

public record ChatResponse(
        String conversationId,
        String answer
) {}
