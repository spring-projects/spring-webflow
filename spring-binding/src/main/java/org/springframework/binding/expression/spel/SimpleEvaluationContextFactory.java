/*
 * Copyright 2002-2018 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.springframework.binding.expression.spel;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import org.springframework.binding.convert.ConversionService;
import org.springframework.expression.EvaluationContext;
import org.springframework.expression.PropertyAccessor;
import org.springframework.expression.spel.support.DataBindingPropertyAccessor;
import org.springframework.expression.spel.support.SimpleEvaluationContext;
import org.springframework.util.Assert;

/**
 * Creates {@link SimpleEvaluationContext}, for use with data binding.
 *
 * <p>Expressions evaluated through this factory typically contain
 * user-supplied property paths, e.g. request parameter names.
 * Therefore, only {@link PropertyAccessor}s that pass the configured
 * {@link #setPropertyAccessorPredicate(Predicate) filter} are used, along with a
 * {@link DataBindingPropertyAccessor} that is always added last.
 *
 * @author Rossen Stoyanchev
 * @since 2.4.8
 */
public class SimpleEvaluationContextFactory implements EvaluationContextFactory {

	private static final PropertyAccessor dataBindingPropertyAccessor =
			DataBindingPropertyAccessor.forReadWriteAccess();


	private final List<PropertyAccessor> propertyAccessors;

	private Predicate<PropertyAccessor> propertyAccessorPredicate;

	private PropertyAccessor[] accessorsToUse;  // null in legacy mode, with a shared accessor list

	private final ConversionService conversionService;


	/**
	 * Constructor with the initial list of accessors, and a filter that decides
	 * which to use for data binding.
	 * @param propertyAccessors the initial accessors; the list is copied
	 * @param conversionService the conversion service to use
	 * @param propertyAccessorPredicate the filter for accessors to use
	 * @since 2.5.3
	 */
	public SimpleEvaluationContextFactory(List<PropertyAccessor> propertyAccessors,
			ConversionService conversionService, Predicate<PropertyAccessor> propertyAccessorPredicate) {

		Assert.notNull(propertyAccessorPredicate, "PropertyAccessor filter is required");
		this.propertyAccessors = new ArrayList<>(propertyAccessors);
		this.propertyAccessorPredicate = propertyAccessorPredicate;
		this.conversionService = conversionService;
		this.accessorsToUse = initAccessorsToUse();
	}

	/**
	 * Legacy constructor with a list of accessors that is shared with the caller.
	 * The list is treated as final
	 * @param propertyAccessors the accessors to use; the list is checked on
	 * every call to {@link #createContext(Object)}
	 * @param conversionService the conversion service to use
	 * @deprecated as of 2.5.3 in favor of
	 * {@link #SimpleEvaluationContextFactory(List, ConversionService, Predicate)}
	 */
	@Deprecated(since = "2.5.3")
	public SimpleEvaluationContextFactory(List<PropertyAccessor> propertyAccessors,
			ConversionService conversionService) {

		this.propertyAccessors = propertyAccessors;
		this.propertyAccessorPredicate = accessor -> true;
		this.accessorsToUse = null;
		this.conversionService = conversionService;
	}


	private PropertyAccessor[] initAccessorsToUse() {
		List<PropertyAccessor> result = new ArrayList<>(this.propertyAccessors.size() + 1);
		for (PropertyAccessor accessor : this.propertyAccessors) {
			if (this.propertyAccessorPredicate.test(accessor)) {
				result.add(accessor);
			}
		}
		result.add(dataBindingPropertyAccessor);
		return result.toArray(new PropertyAccessor[0]);
	}


	/**
	 * Add a {@link PropertyAccessor} to be used, if it passes the
	 * {@link #setPropertyAccessorPredicate(Predicate) filter}.
	 * <p>Not supported when the factory is created with the deprecated
	 * constructor that shares the list of accessors with the caller.
	 * @param propertyAccessor the accessor to add
	 * @since 2.5.3
	 */
	public void addPropertyAccessor(PropertyAccessor propertyAccessor) {
		Assert.state(this.accessorsToUse != null, "Accessors are managed externally in legacy mode");
		this.propertyAccessors.add(propertyAccessor);
		this.accessorsToUse = initAccessorsToUse();
	}

	/**
	 * Replace the filter that decides which of the registered accessors to use
	 * for data binding. Only accessors scoped to specific.
	 * <p>Not supported when the factory is created with the deprecated
	 * constructor that shares the list of accessors with the caller.
	 * @param accessorPredicate the filter to use
	 * @since 2.5.3
	 */
	public void setPropertyAccessorPredicate(Predicate<PropertyAccessor> accessorPredicate) {
		Assert.state(this.accessorsToUse != null, "Accessors are managed externally in legacy mode");
		Assert.notNull(accessorPredicate, "accessorPredicate is required");
		this.propertyAccessorPredicate = accessorPredicate;
		this.accessorsToUse = initAccessorsToUse();
	}


	@Override
	public EvaluationContext createContext(Object rootObject) {
		return SimpleEvaluationContext
				.forPropertyAccessors(getAccessorsArray())
				.withConversionService(conversionService.getDelegateConversionService())
				.withAssignmentDisabled()
				.withRootObject(rootObject)
				.build();
	}

	private PropertyAccessor[] getAccessorsArray() {
		return (this.accessorsToUse != null ? this.accessorsToUse : initAccessorsToUse());
	}

}
