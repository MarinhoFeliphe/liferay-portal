/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.workflow.kaleo.runtime.internal.condition;

import com.dashjoin.jsonata.Jsonata;

import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.workflow.kaleo.model.KaleoCondition;
import com.liferay.portal.workflow.kaleo.runtime.ExecutionContext;
import com.liferay.portal.workflow.kaleo.runtime.condition.ConditionEvaluator;
import com.liferay.portal.workflow.kaleo.runtime.util.ScriptingContextBuilder;

import java.util.HashMap;
import java.util.Map;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Feliphe Marinho
 */
@Component(
	property = "scripting.language=jsonata", service = ConditionEvaluator.class
)
public class JSONataConditionEvaluator implements ConditionEvaluator {

	@Override
	public String evaluate(
			KaleoCondition kaleoCondition, ExecutionContext executionContext)
		throws PortalException {

		Jsonata jsonata = Jsonata.jsonata(
			kaleoCondition.getScript(),
			Jsonata.Options.builder(
			).sequence(
				10000
			).stack(
				100
			).timeout(
				5000L
			).build());

		Object result = jsonata.evaluate(_getInput(executionContext));

		if (result instanceof String transitionName) {
			return transitionName;
		}

		throw new IllegalStateException(
			"Conditional did not return a transition name for script " +
				kaleoCondition.getScript());
	}

	private Map<String, Object> _getInput(ExecutionContext executionContext)
		throws PortalException {

		Map<String, Object> input = new HashMap<>();

		Map<String, Object> inputObjects =
			_scriptingContextBuilder.buildScriptingContext(executionContext);

		for (Map.Entry<String, Object> entry : inputObjects.entrySet()) {
			Object value = entry.getValue();

			if (!(value instanceof Boolean) && !(value instanceof Number) &&
				!(value instanceof String)) {

				continue;
			}

			input.put(entry.getKey(), value);
		}

		return input;
	}

	@Reference
	private ScriptingContextBuilder _scriptingContextBuilder;

}