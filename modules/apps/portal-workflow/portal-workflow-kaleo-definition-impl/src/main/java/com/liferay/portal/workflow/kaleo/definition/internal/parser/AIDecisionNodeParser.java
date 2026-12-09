/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.workflow.kaleo.definition.internal.parser;

import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.xml.Element;
import com.liferay.portal.workflow.kaleo.definition.AIDecision;
import com.liferay.portal.workflow.kaleo.definition.NodeType;
import com.liferay.portal.workflow.kaleo.definition.Setting;
import com.liferay.portal.workflow.kaleo.definition.internal.parser.util.NodeParserUtil;
import com.liferay.portal.workflow.kaleo.definition.parser.NodeParser;

import java.util.HashSet;
import java.util.Set;

import org.osgi.service.component.annotations.Component;

/**
 * @author Feliphe Marinho
 */
@Component(service = NodeParser.class)
public class AIDecisionNodeParser implements NodeParser<AIDecision> {

	@Override
	public NodeType getNodeType() {
		return NodeType.AI_DECISION;
	}

	@Override
	public AIDecision parse(Element element) throws PortalException {
		AIDecision aiDecision = new AIDecision(
			StringUtil.trim(element.elementText("description")),
			element.elementTextTrim("name"));

		aiDecision.setLabelMap(
			NodeParserUtil.parseLabels(element.element("labels")));
		aiDecision.setMetadata(element.elementTextTrim("metadata"));

		Set<Setting> settings = new HashSet<>();

		NodeParserUtil.addJSONArraySetting(
			element, "input-variables", "inputVariables", settings);

		String modelName = element.elementTextTrim("model-name");

		if (modelName != null) {
			settings.add(new Setting("modelName", modelName));
		}

		String modelProvider = element.elementTextTrim("model-provider");

		if (modelProvider != null) {
			settings.add(new Setting("modelProvider", modelProvider));
		}

		NodeParserUtil.addJSONArraySetting(
			element, "output-variables", "outputVariables", settings);
		NodeParserUtil.addJSONArraySetting(
			element, "parameters", "parameters", settings);

		settings.add(new Setting("prompt", element.elementTextTrim("prompt")));

		String rag = element.elementTextTrim("rag");

		if (rag != null) {
			settings.add(new Setting("rag", rag));
		}

		NodeParserUtil.addJSONArraySetting(element, "tools", "tools", settings);

		settings.add(
			new Setting(
				"userMessage", element.elementTextTrim("user-message")));

		aiDecision.setSettings(settings);

		return aiDecision;
	}

}