package sample.ui.config;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.ViewResolver;
import org.springframework.webflow.config.AbstractFlowConfiguration;
import org.springframework.webflow.definition.registry.FlowDefinitionRegistry;
import org.springframework.webflow.engine.builder.support.FlowBuilderServices;
import org.springframework.webflow.executor.FlowExecutor;
import org.springframework.webflow.mvc.builder.MvcViewFactoryCreator;
import org.springframework.webflow.security.SecurityFlowExecutionListener;
import org.thymeleaf.spring5.SpringTemplateEngine;
import org.thymeleaf.spring5.webflow.view.AjaxThymeleafViewResolver;
import org.thymeleaf.spring5.webflow.view.FlowAjaxThymeleafView;

import sample.ui.flow.UsersFlowHandler;

@Configuration
public class WebFlowConfig extends AbstractFlowConfiguration {

	@Bean
	public FlowExecutor flowExecutor(FlowDefinitionRegistry flowRegistry) {
		return getFlowExecutorBuilder(flowRegistry).addFlowExecutionListener(new SecurityFlowExecutionListener(), "*")
				.build();
	}

	@Bean
	public FlowDefinitionRegistry flowRegistry(FlowBuilderServices flowBuilderServices) {
		return getFlowDefinitionRegistryBuilder(flowBuilderServices).setBasePath("classpath*:/templates")
				.addFlowLocationPattern("/**/*-flow.xml").build();
	}

	@Bean
	public FlowBuilderServices flowBuilderServices(MvcViewFactoryCreator mvcViewFactoryCreator) {
		return getFlowBuilderServicesBuilder().setViewFactoryCreator(mvcViewFactoryCreator)
				// .setValidator(validator())
				.setDevelopmentMode(true).build();
	}

	@Bean
	public MvcViewFactoryCreator mvcViewFactoryCreator(List<ViewResolver> viewResolvers) {
		MvcViewFactoryCreator factoryCreator = new MvcViewFactoryCreator();
		factoryCreator.setViewResolvers(viewResolvers);
		factoryCreator.setUseSpringBeanBinding(true);
		return factoryCreator;
	}

	@Bean
	public AjaxThymeleafViewResolver ajaxThymeleafViewResolver(SpringTemplateEngine springTemplateEngine) {
		AjaxThymeleafViewResolver viewResolver = new AjaxThymeleafViewResolver();
		viewResolver.setViewClass(FlowAjaxThymeleafView.class);
		viewResolver.setTemplateEngine(springTemplateEngine);
		return viewResolver;
	}

	// @Bean
	// public LocalValidatorFactoryBean validator() {
	// return new LocalValidatorFactoryBean();
	// }

	@Bean(name = "users/createUser")
	public UsersFlowHandler usersFlowHandler() {
		return new UsersFlowHandler();
	}
}
