/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.workflow.kaleo.definition.internal.parser;

import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.xml.Element;
import com.liferay.portal.workflow.kaleo.definition.Condition;
import com.liferay.portal.workflow.kaleo.definition.NodeType;
import com.liferay.portal.workflow.kaleo.definition.internal.parser.util.NodeParserUtil;
import com.liferay.portal.workflow.kaleo.definition.parser.NodeParser;

import org.osgi.service.component.annotations.Component;

/**
 * @author Feliphe Marinho
 */
@Component(service = NodeParser.class)
public class ConditionNodeParser implements NodeParser<Condition> {

	@Override
	public NodeType getNodeType() {
		return NodeType.CONDITION;
	}

	@Override
	public Condition parse(Element element) throws PortalException {
		String name = element.elementTextTrim("name");
		String description = StringUtil.trim(
			element.elementText("description"));
		String script = element.elementText("script");
		String scriptLanguage = element.elementTextTrim("script-language");
		String scriptRequiredContexts = element.elementTextTrim(
			"script-required-contexts");

		Condition condition = new Condition(
			name, description, script, scriptLanguage, scriptRequiredContexts);

		condition.setMetadata(element.elementTextTrim("metadata"));

		NodeParserUtil.parseActionsElement(
			element.element("actions"), condition);

		condition.setLabelMap(
			NodeParserUtil.parseLabels(element.element("labels")));

		NodeParserUtil.parseTimerElements(element.element("timers"), condition);

		return condition;
	}

}