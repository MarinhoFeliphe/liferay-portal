/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.workflow.kaleo.definition.internal.parser;

import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.xml.Element;
import com.liferay.portal.workflow.kaleo.definition.Fork;
import com.liferay.portal.workflow.kaleo.definition.NodeType;
import com.liferay.portal.workflow.kaleo.definition.internal.parser.util.NodeParserUtil;
import com.liferay.portal.workflow.kaleo.definition.parser.NodeParser;

import org.osgi.service.component.annotations.Component;

/**
 * @author Feliphe Marinho
 */
@Component(service = NodeParser.class)
public class ForkNodeParser implements NodeParser<Fork> {

	@Override
	public NodeType getNodeType() {
		return NodeType.FORK;
	}

	@Override
	public Fork parse(Element element) throws PortalException {
		Fork fork = new Fork(
			element.elementTextTrim("name"),
			StringUtil.trim(element.elementText("description")));

		fork.setMetadata(element.elementTextTrim("metadata"));

		NodeParserUtil.parseActionsElement(element.element("actions"), fork);

		fork.setLabelMap(NodeParserUtil.parseLabels(element.element("labels")));

		NodeParserUtil.parseTimerElements(element.element("timers"), fork);

		return fork;
	}

}