package com.trailmate.ai.support;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

/**
 * AI ChatClient 工厂：延迟创建并复用带 Spring AI 原生请求/响应日志的客户端。
 *
 * <p>无模型环境下 {@link ChatClient.Builder} 可能不存在，本工厂只在真正调用模型时
 * 才解析构建器，因此应用仍可正常启动并按降级路径运行。</p>
 */
@Component
public class AiChatClientFactory {

    private final ObjectProvider<ChatClient.Builder> builderProvider;
    private volatile ChatClient chatClient;

    /**
     * 创建 ChatClient 工厂。
     *
     * @param builderProvider 由 Spring AI 自动配置提供的构建器
     */
    public AiChatClientFactory(ObjectProvider<ChatClient.Builder> builderProvider) {
        this.builderProvider = builderProvider;
    }

    /**
     * 获取共享 ChatClient；首次调用时构建，之后复用。
     *
     * <p>{@link SimpleLoggerAdvisor} 在实际模型调用时以 DEBUG 输出请求与响应；
     * 未配置模型时不会执行到此处。构建器缺失属于服务端配置错误，不向用户泄露细节。</p>
     *
     * @return 可用的 ChatClient
     */
    public ChatClient get() {
        ChatClient current = chatClient;
        if (current == null) {
            synchronized (this) {
                current = chatClient;
                if (current == null) {
                    ChatClient.Builder builder = builderProvider.getIfAvailable();
                    if (builder == null) {
                        throw new IllegalStateException("ChatClient.Builder unavailable");
                    }
                    current = builder
                            .defaultAdvisors(SimpleLoggerAdvisor.builder().build())
                            .build();
                    chatClient = current;
                }
            }
        }
        return current;
    }
}
