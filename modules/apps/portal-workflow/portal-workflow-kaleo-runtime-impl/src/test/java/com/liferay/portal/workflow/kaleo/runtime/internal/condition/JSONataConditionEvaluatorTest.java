/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.workflow.kaleo.runtime.internal.condition;

import com.dashjoin.jsonata.JException;

import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.portal.workflow.kaleo.model.KaleoCondition;
import com.liferay.portal.workflow.kaleo.runtime.ExecutionContext;
import com.liferay.portal.workflow.kaleo.runtime.condition.ConditionEvaluator;
import com.liferay.portal.workflow.kaleo.runtime.util.ScriptingContextBuilder;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Feliphe Marinho
 */
public class JSONataConditionEvaluatorTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() throws Exception {
		ScriptingContextBuilder scriptingContextBuilder = Mockito.mock(
			ScriptingContextBuilder.class);

		Mockito.when(
			scriptingContextBuilder.buildScriptingContext(_executionContext)
		).thenReturn(
			HashMapBuilder.<String, Object>put(
				"entryClassName", "com.liferay.blogs.model.BlogsEntry"
			).put(
				"entryClassPK", "1500"
			).put(
				"entryType", "Blog Entry"
			).put(
				"serviceContext", new ServiceContext()
			).put(
				"userId", 20123L
			).build()
		);

		ReflectionTestUtil.setFieldValue(
			_conditionEvaluator, "_scriptingContextBuilder",
			scriptingContextBuilder);
	}

	@Test
	public void testEvaluate() throws Exception {
		Assert.assertEquals(
			"approve",
			_evaluate("$exists(serviceContext) ? \"review\" : \"approve\""));
		Assert.assertEquals(
			"review",
			_evaluate(
				"entryClassName = \"com.liferay.blogs.model.BlogsEntry\" and " +
					"$number(entryClassPK) > 1000 ? \"review\" : \"approve\""));
		Assert.assertEquals(
			"review", _evaluate("userId = 20123 ? \"review\" : \"approve\""));
		Assert.assertEquals(
			"Wiki Entry", _evaluate("$replace(entryType, \"Blog\", \"Wiki\")"));
		Assert.assertEquals(
			"xbxbab", _evaluate("$replace(\"ababab\", \"a\", \"x\", 2)"));
		Assert.assertEquals(
			"aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa!",
			_evaluate(
				"$replace(\"aaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaaa!\", " +
					"\"^(.*a){12}$\", \"x\", 1)"));
		Assert.assertEquals(
			"review", _evaluate("10 / 2 = 5 ? \"review\" : \"approve\""));

		Assert.assertThrows(
			IllegalStateException.class,
			() -> _evaluate("$number(entryClassPK) > 1000"));
		Assert.assertThrows(
			IllegalStateException.class, () -> _evaluate("missing"));
		Assert.assertThrows(
			JException.class,
			() -> _evaluate("($f := function($n) { 1 + $f($n) }; $f(1))"));
		Assert.assertThrows(
			JException.class, () -> _evaluate("entryClassPK > 1000"));
		Assert.assertThrows(JException.class, () -> _evaluate("entryType ="));

		for (String script :
				new String[] {
					"$contains(entryType, /Blog/) ? \"review\" : \"approve\"",
					"$eval(\"\\\"review\\\"\")",
					"$eval(\"$contains(entryType, /\" & entryType & \"/)\")",
					"$replace(entryType, /Blog/, \"Wiki\")",
					"($regex := /Blog/; $contains(entryType, $regex) ? " +
						"\"review\" : \"approve\")",
					"(function($value) { $contains($value, /Blog/) })" +
						"(entryType) ? \"review\" : \"approve\""
				}) {

			Assert.assertThrows(
				script, IllegalArgumentException.class,
				() -> _evaluate(script));
		}
	}

	private String _evaluate(String script) throws Exception {
		KaleoCondition kaleoCondition = Mockito.mock(KaleoCondition.class);

		Mockito.when(
			kaleoCondition.getScript()
		).thenReturn(
			script
		);

		return _conditionEvaluator.evaluate(kaleoCondition, _executionContext);
	}

	private final ConditionEvaluator _conditionEvaluator =
		new JSONataConditionEvaluator();
	private final ExecutionContext _executionContext = Mockito.mock(
		ExecutionContext.class);

}