/*
 * Copyright 2002-2026 the original author or authors.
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
package org.springframework.faces.security;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import org.springframework.expression.Expression;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;

/**
 * Unit tests for {@link FaceletsAuthorizeTag}.
 * @author Rossen Stoyanchev
 */
public class FaceletsAuthorizeTagTests {

	@Test
	public void testIfAllGrantedWithOneRole() {
		FaceletsAuthorizeTag tag = new FaceletsAuthorizeTag();
		tag.setIfAllGranted("ROLE_A");
		assertEquals("hasRole('ROLE_A')", tag.getAccess());
	}

	@Test
	public void testIfAllGrantedWithMultipleRoles() {
		FaceletsAuthorizeTag tag = new FaceletsAuthorizeTag();
		tag.setIfAllGranted("ROLE_A, ROLE_B, ROLE_C");
		assertEquals("hasRole('ROLE_A') and hasRole('ROLE_B') and hasRole('ROLE_C')", tag.getAccess());
	}

	@Test
	public void testIfAnyGrantedWithOneRole() {
		FaceletsAuthorizeTag tag = new FaceletsAuthorizeTag();
		tag.setIfAnyGranted("ROLE_A");
		assertEquals("hasAnyRole('ROLE_A')", tag.getAccess());
	}

	@Test
	public void testIfAnyGrantedWithMultipleRole() {
		FaceletsAuthorizeTag tag = new FaceletsAuthorizeTag();
		tag.setIfAnyGranted("ROLE_A, ROLE_B, ROLE_C");
		assertEquals("hasAnyRole('ROLE_A','ROLE_B','ROLE_C')", tag.getAccess());
	}

	@Test
	public void testIfNoneGrantedWithOneRole() {
		FaceletsAuthorizeTag tag = new FaceletsAuthorizeTag();
		tag.setIfNotGranted("ROLE_A");
		assertEquals("!hasAnyRole('ROLE_A')", tag.getAccess());
	}

	@Test
	public void testIfNoneGrantedWithMultipleRole() {
		FaceletsAuthorizeTag tag = new FaceletsAuthorizeTag();
		tag.setIfNotGranted("ROLE_A, ROLE_B, ROLE_C");
		assertEquals("!hasAnyRole('ROLE_A','ROLE_B','ROLE_C')", tag.getAccess());
	}

	@Test
	public void testIfAllAnyNotGranted() {
		FaceletsAuthorizeTag tag = new FaceletsAuthorizeTag();
		tag.setIfAllGranted("ROLE_A");
		tag.setIfAnyGranted("ROLE_B");
		tag.setIfNotGranted("ROLE_C");
		assertEquals("hasRole('ROLE_A') and hasAnyRole('ROLE_B') and !hasAnyRole('ROLE_C')", tag.getAccess());
	}

	@Test
	public void testIfAllGrantedWithQuoteInRole() {
		FaceletsAuthorizeTag tag = new FaceletsAuthorizeTag();
		tag.setIfAllGranted("ROLE_A') or ('x'=='x");
		assertEquals("hasRole('ROLE_A'') or (''x''==''x')", tag.getAccess());
	}

	@Test
	public void testIfAnyGrantedWithQuoteInRole() {
		FaceletsAuthorizeTag tag = new FaceletsAuthorizeTag();
		tag.setIfAnyGranted("ROLE_A') or ('x'=='x");
		assertEquals("hasAnyRole('ROLE_A'') or (''x''==''x')", tag.getAccess());
	}

	@Test
	public void testIfNotGrantedWithQuoteInRole() {
		FaceletsAuthorizeTag tag = new FaceletsAuthorizeTag();
		tag.setIfNotGranted("ROLE_A') and ('x'=='x");
		assertEquals("!hasAnyRole('ROLE_A'') and (''x''==''x')", tag.getAccess());
	}

	@Test
	public void testQuoteInRoleIsEvaluatedAsRoleName() {
		FaceletsAuthorizeTag tag = new FaceletsAuthorizeTag();
		tag.setIfAnyGranted("ROLE_A') or ('x'=='x");
		NoAuthorities root = new NoAuthorities();
		Expression expression = new SpelExpressionParser().parseExpression(tag.getAccess());
		Boolean granted = expression.getValue(new StandardEvaluationContext(root), Boolean.class);
		assertEquals(Boolean.FALSE, granted);
		assertEquals("ROLE_A') or ('x'=='x", root.requestedRole);
	}

	/**
	 * Stands in for Spring Security's SecurityExpressionRoot: the principal holds no
	 * authority, so the access expression can only be true if the role name altered it.
	 */
	public static class NoAuthorities {

		private String requestedRole;

		public boolean hasRole(String role) {
			this.requestedRole = role;
			return false;
		}

		public boolean hasAnyRole(String... roles) {
			this.requestedRole = (roles.length == 1 ? roles[0] : String.join(",", roles));
			return false;
		}
	}

}
