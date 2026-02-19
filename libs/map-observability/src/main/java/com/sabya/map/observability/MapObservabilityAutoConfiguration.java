package com.sabya.map.observability;

import io.opentelemetry.api.GlobalOpenTelemetry;
import io.opentelemetry.api.trace.Tracer;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;


@AutoConfiguration
public class MapObservabilityAutoConfiguration {

	@Bean
	@ConditionalOnMissingBean(Tracer.class)
	public Tracer mapTracer() {
		return GlobalOpenTelemetry.getTracer("com.sabya.map", "1.0.0");
	}
}
