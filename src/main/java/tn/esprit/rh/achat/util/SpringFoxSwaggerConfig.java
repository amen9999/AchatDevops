package tn.esprit.rh.achat.util;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.lang.reflect.Field;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.ReflectionUtils;
import org.springframework.web.servlet.mvc.method.RequestMappingInfoHandlerMapping;
import springfox.documentation.builders.ApiInfoBuilder;
import springfox.documentation.builders.PathSelectors;
import springfox.documentation.builders.RequestHandlerSelectors;
import springfox.documentation.service.ApiInfo;
import springfox.documentation.service.ApiKey;
import springfox.documentation.service.AuthorizationScope;
import springfox.documentation.service.SecurityReference;
import springfox.documentation.spi.DocumentationType;
import springfox.documentation.spi.service.contexts.SecurityContext;
import springfox.documentation.spring.web.plugins.Docket;
import springfox.documentation.spring.web.plugins.WebMvcRequestHandlerProvider;
import springfox.documentation.swagger2.annotations.EnableSwagger2;


@Configuration
@EnableSwagger2
public class SpringFoxSwaggerConfig {

	public static final String AUTHORIZATION_HEADER = "Authorization";

	@Bean
	public Docket api() {
		return new Docket(DocumentationType.SWAGGER_2)
				.apiInfo(apiEndPointsInfo())
				.securityContexts(Collections.singletonList(securityContext()))
				.securitySchemes(Arrays.asList(apiKey()))
				.select()
				.apis(RequestHandlerSelectors.basePackage("tn.esprit.rh.achat.controllers"))
				.paths(PathSelectors.any())
				.build();
	}
	
	/**
	 * Springfox 3 ne lit pas les routes d'Actuator avec Spring Boot 2.6+ (NullPointerException au démarrage).
	 * On lui cache ces routes : elles n'ont pas à figurer dans la documentation de l'API.
	 */
	@Bean
	public static BeanPostProcessor springfoxHandlerFilter() {
		return new BeanPostProcessor() {
			@Override
			@SuppressWarnings("unchecked")
			public Object postProcessAfterInitialization(Object bean, String beanName) {
				if (bean instanceof WebMvcRequestHandlerProvider) {
					Field field = ReflectionUtils.findField(bean.getClass(), "handlerMappings");
					ReflectionUtils.makeAccessible(field);
					List<RequestMappingInfoHandlerMapping> mappings =
							(List<RequestMappingInfoHandlerMapping>) ReflectionUtils.getField(field, bean);
					mappings.removeIf(mapping -> mapping.getPatternParser() != null);
				}
				return bean;
			}
		};
	}

    private ApiInfo apiEndPointsInfo() {
        return new ApiInfoBuilder()
                .title("My STOCK PROJECT")
                .description("Micro-Service Documentation")
                .version("1.0.0")
                .build();
    }

	private ApiKey apiKey() {
		return new ApiKey("Bearer", AUTHORIZATION_HEADER, "header");
	}
	
	
	private SecurityContext securityContext() {
		return SecurityContext.builder()
				.securityReferences(defaultAuth())
				.build();
	}

	private List<SecurityReference> defaultAuth() {
		AuthorizationScope authorizationScope = new AuthorizationScope("global", "accessEverything");
		AuthorizationScope[] authorizationScopes = new AuthorizationScope[1];
		authorizationScopes[0] = authorizationScope;
		return Arrays.asList(new SecurityReference("Bearer", authorizationScopes)); 

	}
}