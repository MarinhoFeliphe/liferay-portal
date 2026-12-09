/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.workflow.kaleo.definition.internal.parser;

import com.liferay.portal.kernel.exception.PortalException;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.xml.Element;
import com.liferay.portal.workflow.kaleo.definition.JoinXor;
import com.liferay.portal.workflow.kaleo.definition.NodeType;
import com.liferay.portal.workflow.kaleo.definition.internal.parser.util.NodeParserUtil;
import com.liferay.portal.workflow.kaleo.definition.parser.NodeParser;

import org.osgi.service.component.annotations.Component;

/**
 * @author Feliphe Marinho
 */
@Component(service = NodeParser.class)
public class JoinXorNodeParser implements NodeParser<JoinXor> {

	@Override
	public NodeType getNodeType() {
		return NodeType.JOIN_XOR;
	}

	@Override
	public JoinXor parse(Element element) throws PortalException {
		JoinXor joinXor = new JoinXor(
			element.elementTextTrim("name"),
			StringUtil.trim(element.elementText("description")));

		joinXor.setMetadata(element.elementTextTrim("metadata"));

		NodeParserUtil.parseActionsElement(element.element("actions"), joinXor);

		joinXor.setLabelMap(
			NodeParserUtil.parseLabels(element.element("labels")));

		NodeParserUtil.parseTimerElements(element.element("timers"), joinXor);

		return joinXor;
	}

}