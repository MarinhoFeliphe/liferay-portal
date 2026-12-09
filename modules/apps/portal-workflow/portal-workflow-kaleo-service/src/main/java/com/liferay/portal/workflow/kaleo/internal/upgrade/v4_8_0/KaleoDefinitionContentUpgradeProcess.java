/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.workflow.kaleo.internal.upgrade.v4_8_0;

import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.dao.jdbc.AutoBatchPreparedStatementUtil;
import com.liferay.portal.kernel.json.JSONArray;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.upgrade.UpgradeProcess;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.workflow.kaleo.definition.util.WorkflowDefinitionContentUtil;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;

import java.util.Objects;

/**
 * @author Feliphe Marinho
 */
public class KaleoDefinitionContentUpgradeProcess extends UpgradeProcess {

	@Override
	protected void doUpgrade() throws Exception {
		_upgradeContent("kaleoDefinitionId", "KaleoDefinition");
		_upgradeContent("kaleoDefinitionVersionId", "KaleoDefinitionVersion");
	}

	private String _upgradeContent(String content) throws Exception {
		if (Validator.isNull(content)) {
			return null;
		}

		JSONObject jsonObject = JSONFactoryUtil.createJSONObject(
			WorkflowDefinitionContentUtil.toJSON(content));

		JSONArray jsonArray = jsonObject.getJSONArray("#child-nodes");

		if (jsonArray == null) {
			return null;
		}

		boolean upgraded = false;

		for (int i = 0; i < jsonArray.length(); i++) {
			JSONObject nodeJSONObject = jsonArray.getJSONObject(i);

			if (!Objects.equals(
					nodeJSONObject.getString("#tag-name"), "service")) {

				continue;
			}

			_upgradeServiceNode(nodeJSONObject);

			upgraded = true;
		}

		if (!upgraded) {
			return null;
		}

		jsonObject.put("xmlns:ai-hub", "urn:liferay.com:ai-hub-workflow");

		return jsonObject.toString();
	}

	private void _upgradeContent(String columnName, String tableName)
		throws Exception {

		try (Statement statement = connection.createStatement();

			ResultSet resultSet = statement.executeQuery(
				StringBundler.concat(
					"select content, ctCollectionId, ", columnName, " from ",
					tableName));

			PreparedStatement preparedStatement =
				AutoBatchPreparedStatementUtil.autoBatch(
					connection,
					StringBundler.concat(
						"update ", tableName,
						" set content = ? where ctCollectionId = ? and ",
						columnName, " = ?"))) {

			while (resultSet.next()) {
				String content = _upgradeContent(
					resultSet.getString("content"));

				if (content == null) {
					continue;
				}

				preparedStatement.setString(1, content);
				preparedStatement.setLong(
					2, resultSet.getLong("ctCollectionId"));
				preparedStatement.setLong(3, resultSet.getLong(columnName));

				preparedStatement.addBatch();
			}

			preparedStatement.executeBatch();
		}
	}

	private void _upgradeServiceNode(JSONObject jsonObject) {
		JSONArray jsonArray = jsonObject.getJSONArray("#child-nodes");

		for (int i = 0; i < jsonArray.length(); i++) {
			JSONObject childNodeJSONObject = jsonArray.getJSONObject(i);

			String tagName = childNodeJSONObject.getString("#tag-name");

			if (!ArrayUtil.contains(_SETTING_TAG_NAMES, tagName)) {
				continue;
			}

			childNodeJSONObject.put("#tag-name", "ai-hub:" + tagName);
		}

		jsonObject.put("#tag-name", "ai-hub:service");
	}

	private static final String[] _SETTING_TAG_NAMES = {
		"input-variables", "java-delegate", "output-variables"
	};

}