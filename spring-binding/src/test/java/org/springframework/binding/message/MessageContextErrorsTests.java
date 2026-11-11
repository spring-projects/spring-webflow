package org.springframework.binding.message;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.apache.el.ExpressionFactoryImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.binding.expression.ExpressionParser;
import org.springframework.binding.expression.ParserContext;
import org.springframework.binding.expression.el.ELExpressionParser;
import org.springframework.binding.expression.spel.SpringELExpressionParser;
import org.springframework.binding.expression.support.SimpleParserContext;
import org.springframework.context.support.StaticMessageSource;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.validation.DefaultMessageCodesResolver;
import org.springframework.validation.MapBindingResult;

public class MessageContextErrorsTests {

	private DefaultMessageContext context;
	private MessageContextErrors errors;

	@BeforeEach
	public void setUp() {
		StaticMessageSource messageSource = new StaticMessageSource();
		messageSource.addMessage("foo", Locale.getDefault(), "bar");
		messageSource.addMessage("bar", Locale.getDefault(), "{0}");

		context = new DefaultMessageContext(messageSource);

		SpringELExpressionParser parser = new SpringELExpressionParser(new SpelExpressionParser());
		DefaultMessageCodesResolver resolver = new DefaultMessageCodesResolver();
		errors = new MessageContextErrors(context, "object", new Object(), parser, resolver, null);
	}

	@Test
	public void testReject() {
		errors.reject("foo");
		errors.reject("bogus", "baz");
		errors.reject("bar", new Object[] { "boop" }, null);

		Message msg = context.getAllMessages()[0];
		assertEquals(null, msg.getSource());
		assertEquals("bar", msg.getText());
		assertEquals(Severity.ERROR, msg.getSeverity());

		msg = context.getAllMessages()[1];
		assertEquals(null, msg.getSource());
		assertEquals("baz", msg.getText());
		assertEquals(Severity.ERROR, msg.getSeverity());

		msg = context.getAllMessages()[2];
		assertEquals(null, msg.getSource());
		assertEquals("boop", msg.getText());
		assertEquals(Severity.ERROR, msg.getSeverity());
	}

	@Test
	public void testRejectValue() {
		errors.rejectValue("class", "foo");
		errors.rejectValue("class", "bogus", "baz");
		errors.rejectValue("class", "bar", new Object[] { "boop" }, null);

		Message msg = context.getAllMessages()[0];
		assertEquals("class", msg.getSource());
		assertEquals("bar", msg.getText());
		assertEquals(Severity.ERROR, msg.getSeverity());

		msg = context.getAllMessages()[1];
		assertEquals("class", msg.getSource());
		assertEquals("baz", msg.getText());
		assertEquals(Severity.ERROR, msg.getSeverity());

		msg = context.getAllMessages()[2];
		assertEquals("class", msg.getSource());
		assertEquals("boop", msg.getText());
		assertEquals(Severity.ERROR, msg.getSeverity());
	}

	@Test
	public void testRejectValueWithUnparseableFieldDoesNotFail() {
		MapModel model = new MapModel();
		MessageContextErrors errors = new MessageContextErrors(context, "object", model,
				new SpringELExpressionParser(new SpelExpressionParser()), new DefaultMessageCodesResolver(), null);

		errors.rejectValue("entries[a b]", "foo");

		Message msg = context.getAllMessages()[0];
		assertEquals("entries[a b]", msg.getSource());
		assertEquals(Severity.ERROR, msg.getSeverity());
	}

	@Test
	public void testGlobalError() {
		errors.rejectValue(null, "bar", new Object[] { "boop" }, null);
		Message msg = context.getAllMessages()[0];
		assertEquals("", msg.getSource());
		assertEquals("boop", msg.getText());
		assertEquals(Severity.ERROR, msg.getSeverity());
	}

	@Test
	public void testAddAllErrors() {
		MapBindingResult result = new MapBindingResult(new HashMap<>(), "object");
		result.reject("bar", new Object[] { "boop" }, null);
		result.rejectValue("field", "bar", new Object[] { "boop" }, null);
		errors.addAllErrors(result);

		Message msg = context.getAllMessages()[0];
		assertEquals(null, msg.getSource());
		assertEquals("boop", msg.getText());
		assertEquals(Severity.ERROR, msg.getSeverity());

		msg = context.getAllMessages()[1];
		assertEquals("field", msg.getSource());
		assertEquals("boop", msg.getText());
		assertEquals(Severity.ERROR, msg.getSeverity());
	}

	@Test
	public void testFieldParsedWithSimpleParserContext() {
		List<ParserContext> contexts = new ArrayList<>();
		ExpressionParser delegate = new SpringELExpressionParser(new SpelExpressionParser());
		ExpressionParser recording = (expression, parserContext) -> {
			contexts.add(parserContext);
			return delegate.parseExpression(expression, parserContext);
		};
		MapModel model = new MapModel();
		model.getEntries().put("a", null);
		MessageContextErrors errors = new MessageContextErrors(
				context, "object", model, recording, new DefaultMessageCodesResolver(), null);

		errors.rejectValue("entries[a]", "foo");
		errors.getFieldValue("entries[a]");

		assertEquals(2, contexts.size());
		contexts.forEach(c -> assertInstanceOf(SimpleParserContext.class, c));
	}

	@Test
	public void testFieldNotEvaluatedWithUnifiedEl() {
		TrackingModel model = new TrackingModel();
		model.getEntries().put("a", "b");
		ExpressionParser parser = new ELExpressionParser(new ExpressionFactoryImpl());
		MessageContextErrors errors = new MessageContextErrors(
				context, "object", model, parser, new DefaultMessageCodesResolver(), null);

		errors.rejectValue("entries[self.track()]", "foo");
		assertFalse(model.isTracked());
		assertEquals("entries[self.track()]", context.getAllMessages()[0].getSource());

		assertEquals("b", errors.getFieldValue("entries[a]"));
	}

	@Test
	public void testGetGlobalErrors() {

	}

	@Test
	public void testGetFieldErrors() {

	}

	@Test
	public void testGetFieldValue() {

	}


	public static class TrackingModel {

		private final Map<String, String> entries = new HashMap<>();

		private boolean tracked;

		public Map<String, String> getEntries() {
			return entries;
		}

		public TrackingModel getSelf() {
			return this;
		}

		public String track() {
			this.tracked = true;
			return "a";
		}

		public boolean isTracked() {
			return tracked;
		}
	}

	public static class MapModel {

		private final Map<String, String> entries = new HashMap<>();

		public Map<String, String> getEntries() {
			return entries;
		}
	}

}
