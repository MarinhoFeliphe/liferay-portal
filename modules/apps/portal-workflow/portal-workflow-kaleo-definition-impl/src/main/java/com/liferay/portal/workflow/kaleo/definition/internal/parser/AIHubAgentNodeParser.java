/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.workflow.kaleo.definition.internal.parser;

import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.xml.Element;
import com.liferay.portal.workflow.kaleo.definition.AIHubAgent;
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
public class AIHubAgentNodeParser implements NodeParser<AIHubAgent> {

	@Override
	public NodeType getNodeType() {
		return NodeType.AI_HUB_AGENT;
	}

	@Override
	public AIHubAgent parse(Element element) throws PortalException {
		AIHubAgent aiHubAgent = new AIHubAgent(
			StringUtil.trim(element.elementText("description")),
			element.elementTextTrim("name"));

		aiHubAgent.setLabelMap(
			NodeParserUtil.parseLabels(element.element("labels")));
		aiHubAgent.setMetadata(element.elementTextTrim("metadata"));

		Set<Setting> settings = new HashSet<>();

		String agentDefinitionExternalReferenceCode = element.elementTextTrim(
			"agent-definition-external-reference-code");

		if (agentDefinitionExternalReferenceCode != null) {
			settings.add(
				new Setting(
					"agentDefinitionExternalReferenceCode",
					agentDefinitionExternalReferenceCode));
		}

		NodeParserUtil.addJSONArraySetting(
			element, "input-variables", "inputVariables", settings);
		NodeParserUtil.addJSONArraySetting(
			element, "output-variables", "outputVariables", settings);

		String timeout = element.elementTextTrim("timeout");

		if (timeout != null) {
			settings.add(new Setting("timeout", timeout));
		}

		aiHubAgent.setSettings(settings);

		return aiHubAgent;
	}

}