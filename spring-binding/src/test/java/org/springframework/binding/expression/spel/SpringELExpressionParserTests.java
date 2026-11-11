/*
 * Copyright 2004 Broadcom Inc. and/or its subsidiaries. All Rights Reserved.
 * Copyright 2004-present the original author or authors.
 */
package org.springframework.binding.expression.spel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import org.junit.jupiter.api.Test;

import org.springframework.binding.convert.service.DefaultConversionService;
import org.springframework.binding.expression.EvaluationException;
import org.springframework.binding.expression.Expression;
import org.springframework.binding.expression.PropertyNotFoundException;
import org.springframework.binding.expression.support.FluentParserContext;
import org.springframework.binding.expression.support.SimpleParserContext;
import org.springframework.expression.EvaluationContext;
import org.springframework.expression.PropertyAccessor;
import org.springframework.expression.TypedValue;
import org.springframework.expression.spel.standard.SpelExpressionParser;

import static org.easymock.EasyMock.mock;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests for {@link SpringELExpressionParser}.
 */
public class SpringELExpressionParserTests {

	private final SpringELExpressionParser parser = new SpringELExpressionParser(new SpelExpressionParser());


	@Test
	public void customAccessorNotUsedForDataBindingByDefault() {
		parser.addPropertyAccessor(new GlobalPropertyAccessor());

		Expression expression = parser.parseExpression("global", new FluentParserContext());
		assertEquals("globalValue", expression.getValue(new TestBean()));

		Expression dataBindingExpression = parser.parseExpression("global", new SimpleParserContext(TestBean.class));
		assertThrows(EvaluationException.class, () -> dataBindingExpression.getValue(new TestBean()));
	}

	@Test
	public void customAccessorUsedForDataBindingWhenAllowed() {
		parser.setDataBindingPropertyAccessorPredicate(accessor -> accessor instanceof GlobalPropertyAccessor);
		parser.addPropertyAccessor(new GlobalPropertyAccessor());

		Expression expression = parser.parseExpression("global", new SimpleParserContext(TestBean.class));
		assertEquals("globalValue", expression.getValue(new TestBean()));
	}

	@Test
	public void dataBindingFilterAppliedToPreviouslyAddedAccessors() {
		parser.addPropertyAccessor(new GlobalPropertyAccessor());
		Expression expression = parser.parseExpression("global", new SimpleParserContext(TestBean.class));
		assertThrows(EvaluationException.class, () -> expression.getValue(new TestBean()));

		parser.setDataBindingPropertyAccessorPredicate(accessor -> accessor instanceof GlobalPropertyAccessor);
		assertEquals("globalValue", expression.getValue(new TestBean()));
	}

	@Test
	public void mapAccessorUsedForDataBinding() {
		Map<String, Object> map = new HashMap<>();
		map.put("name", "foo");

		Expression expression = parser.parseExpression("name", new SimpleParserContext(Map.class));
		assertEquals("foo", expression.getValue(map));

		expression.setValue(map, "bar");
		assertEquals("bar", map.get("name"));
	}

	@Test
	public void beanPropertiesUsedForDataBinding() {
		TestBean bean = new TestBean();

		Expression expression = parser.parseExpression("name", new SimpleParserContext(TestBean.class));
		expression.setValue(bean, "foo");
		assertEquals("foo", bean.getName());
	}

	@Test
	public void assignmentDisabledForDataBinding() {
		TestBean bean = new TestBean();

		Expression expression = parser.parseExpression("name = 'foo'", new SimpleParserContext(TestBean.class));
		assertThrows(EvaluationException.class, () -> expression.getValue(bean));
		assertNull(bean.getName());

		Expression standardExpression = parser.parseExpression("name = 'foo'", new FluentParserContext());
		standardExpression.getValue(bean);
		assertEquals("foo", bean.getName());
	}

	@Test
	public void setValueWithUnknownNestedProperty() {
		TestBean bean = new TestBean();

		Expression expression = parser.parseExpression("bogus.name", new SimpleParserContext(TestBean.class));
		assertThrows(PropertyNotFoundException.class, () -> expression.setValue(bean, "foo"));

		Expression standardExpression = parser.parseExpression("bogus.name", new FluentParserContext());
		assertThrows(PropertyNotFoundException.class, () -> standardExpression.setValue(bean, "foo"));
	}

	@Test
	@SuppressWarnings("deprecation")
	public void legacyFactoryUsesSharedAccessorList() {
		List<PropertyAccessor> accessors = new ArrayList<>();
		SimpleEvaluationContextFactory factory =
				new SimpleEvaluationContextFactory(accessors, new DefaultConversionService());

		accessors.add(new GlobalPropertyAccessor());

		EvaluationContext context = factory.createContext(new TestBean());
		assertEquals(2, context.getPropertyAccessors().size());
		assertEquals(GlobalPropertyAccessor.class, context.getPropertyAccessors().get(0).getClass());

		assertThrows(IllegalStateException.class, () -> factory.addPropertyAccessor(mock(PropertyAccessor.class)));
		assertThrows(IllegalStateException.class, () -> factory.setPropertyAccessorPredicate(mock(Predicate.class)));
	}


	public static class TestBean {

		private String name;

		public String getName() {
			return name;
		}

		public void setName(String name) {
			this.name = name;
		}
	}


	private static class GlobalPropertyAccessor implements PropertyAccessor {

		@Override
		public Class<?>[] getSpecificTargetClasses() {
			return null;
		}

		@Override
		public boolean canRead(EvaluationContext context, Object target, String name) {
			return "global".equals(name);
		}

		@Override
		public TypedValue read(EvaluationContext context, Object target, String name) {
			return new TypedValue("globalValue");
		}

		@Override
		public boolean canWrite(EvaluationContext context, Object target, String name) {
			return false;
		}

		@Override
		public void write(EvaluationContext context, Object target, String name, Object newValue) {
			throw new UnsupportedOperationException();
		}
	}

}
