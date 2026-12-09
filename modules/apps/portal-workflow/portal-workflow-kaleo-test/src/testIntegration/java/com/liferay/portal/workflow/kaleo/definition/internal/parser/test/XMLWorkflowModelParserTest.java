/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.workflow.kaleo.definition.internal.parser.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.workflow.WorkflowDefinitionFileException;
import com.liferay.portal.kernel.xml.Element;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.workflow.kaleo.definition.Definition;
import com.liferay.portal.workflow.kaleo.definition.Node;
import com.liferay.portal.workflow.kaleo.definition.Transition;
import com.liferay.portal.workflow.kaleo.definition.exception.KaleoDefinitionValidationException;
import com.liferay.portal.workflow.kaleo.definition.parser.NodeParser;
import com.liferay.portal.workflow.kaleo.definition.parser.WorkflowModelParser;

import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.ServiceRegistration;

/**
 * @author Feliphe Marinho
 */
@RunWith(Arquillian.class)
public class XMLWorkflowModelParserTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testParseForeignNodeWithNodeParser() throws Exception {
		AtomicReference<Element> elementAtomicReference =
			new AtomicReference<>();

		ServiceRegistration<NodeParser<Node>> serviceRegistration =
			_registerNodeParser(elementAtomicReference);

		try {
			Definition definition = _parse();

			Node node = definition.getNode("foreign-node");

			Assert.assertEquals(_KEY, node.getKey());

			Element element = elementAtomicReference.get();

			Assert.assertEquals("Hello", element.elementTextTrim("message"));

			Assert.assertEquals(1, node.getIncomingTransitionsCount());

			Map<String, Transition> outgoingTransitions =
				node.getOutgoingTransitions();

			Transition transition = outgoingTransitions.get(
				"foreign-node-to-end");

			Assert.assertSame(
				definition.getNode("end"), transition.getTargetNode());
		}
		finally {
			serviceRegistration.unregister();
		}
	}

	@Test
	public void testParseForeignNodeWithoutNodeParser() throws Exception {
		WorkflowDefinitionFileException workflowDefinitionFileException =
			Assert.assertThrows(
				WorkflowDefinitionFileException.class, this::_parse);

		KaleoDefinitionValidationException.InvalidNodeType invalidNodeType =
			(KaleoDefinitionValidationException.InvalidNodeType)
				workflowDefinitionFileException.getCause();

		Assert.assertEquals(
			StringBundler.concat("{", _NAMESPACE_URI, "}", _KEY),
			invalidNodeType.getNodeType());
	}

	private Definition _parse() throws Exception {
		Class<?> clazz = getClass();

		return _workflowModelParser.parse(
			StringUtil.read(
				clazz.getClassLoader(),
				"com/liferay/portal/workflow/kaleo/dependencies" +
					"/foreign-node-workflow-definition.xml"));
	}

	private ServiceRegistration<NodeParser<Node>> _registerNodeParser(
		AtomicReference<Element> elementAtomicReference) {

		Bundle bundle = FrameworkUtil.getBundle(
			XMLWorkflowModelParserTest.class);

		BundleContext bundleContext = bundle.getBundleContext();

		return bundleContext.registerService(
			(Class<NodeParser<Node>>)(Class<?>)NodeParser.class,
			new NodeParser<Node>() {

				@Override
				public String getKey() {
					return _KEY;
				}

				@Override
				public String getNamespaceURI() {
					return _NAMESPACE_URI;
				}

				@Override
				public Node parse(Element element) {
					elementAtomicReference.set(element);

					return new Node(
						null, element.elementTextTrim("name"),
						element.elementTextTrim("description")) {

						@Override
						public String getKey() {
							return _KEY;
						}

					};
				}

			},
			null);
	}

	private static final String _KEY = "FOREIGN_NODE";

	private static final String _NAMESPACE_URI =
		"urn:liferay.com:test-workflow";

	@Inject
	private WorkflowModelParser _workflowModelParser;

}