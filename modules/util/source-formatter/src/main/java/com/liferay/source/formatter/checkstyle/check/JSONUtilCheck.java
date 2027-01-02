/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.source.formatter.checkstyle.check;

import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;

import com.puppycrawl.tools.checkstyle.api.DetailAST;
import com.puppycrawl.tools.checkstyle.api.FullIdent;
import com.puppycrawl.tools.checkstyle.api.TokenTypes;
import com.puppycrawl.tools.checkstyle.utils.TokenUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * @author Hugo Huijser
 */
public class JSONUtilCheck extends BaseChainedMethodCheck {

	@Override
	public int[] getDefaultTokens() {
		return new int[] {TokenTypes.ASSIGN, TokenTypes.METHOD_CALL};
	}

	@Override
	protected void doVisitToken(DetailAST detailAST) {
		if (detailAST.getType() == TokenTypes.METHOD_CALL) {
			_checkChainedPutCalls(detailAST);
			_checkStringValueOfCalls(detailAST);
			_checkToJSONStringCalls(detailAST);

			return;
		}

		DetailAST parentDetailAST = detailAST.getParent();

		if (!TokenUtil.isOfType(
				parentDetailAST, TokenTypes.EXPR, TokenTypes.VARIABLE_DEF)) {

			return;
		}

		DetailAST nextSiblingDetailAST = parentDetailAST.getNextSibling();

		if ((nextSiblingDetailAST == null) ||
			(nextSiblingDetailAST.getType() != TokenTypes.SEMI)) {

			return;
		}

		DetailAST methodCallDetailAST = _getMethodCallDetailAST(
			detailAST, parentDetailAST);

		if (methodCallDetailAST == null) {
			return;
		}

		String variableName = getVariableName(detailAST, parentDetailAST);

		if (variableName == null) {
			return;
		}

		nextSiblingDetailAST = nextSiblingDetailAST.getNextSibling();

		FullIdent fullIdent = FullIdent.createFullIdent(
			methodCallDetailAST.getFirstChild());

		String methodName = fullIdent.getText();

		FullIdent jsonUtilPutCallFullIdent = _getJSONUtilPutCallFullIdent(
			methodCallDetailAST);

		if (jsonUtilPutCallFullIdent != null) {
			_checkPutCallsToInclude(
				detailAST, nextSiblingDetailAST, jsonUtilPutCallFullIdent,
				variableName);

			if (methodName.equals(jsonUtilPutCallFullIdent.getText()) &&
				(parentDetailAST.getType() == TokenTypes.VARIABLE_DEF)) {

				_checkToStringCall(
					detailAST, nextSiblingDetailAST, methodName, variableName);
			}

			return;
		}

		if (methodName.equals("JSONUtil.toJSONArray")) {
			if (parentDetailAST.getType() == TokenTypes.VARIABLE_DEF) {
				_checkToStringCall(
					detailAST, nextSiblingDetailAST, methodName, variableName);
			}

			return;
		}

		DetailAST elistDetailAST = methodCallDetailAST.findFirstToken(
			TokenTypes.ELIST);

		if (elistDetailAST.getChildCount() > 0) {
			return;
		}

		if (_isJSONFactoryMethodCall(
				detailAST, "createJSONArray", methodName)) {

			_checkPutCalls(
				detailAST, nextSiblingDetailAST, fullIdent, variableName);
			_checkToJSONArrayCalls(
				detailAST, nextSiblingDetailAST, variableName);
		}
		else if (_isJSONFactoryMethodCall(
					detailAST, "createJSONObject", methodName)) {

			_checkPutCalls(
				detailAST, nextSiblingDetailAST, fullIdent, variableName);
		}
	}

	private void _checkChainedPutCalls(DetailAST methodCallDetailAST) {
		DetailAST firstChildDetailAST = methodCallDetailAST.getFirstChild();

		if (firstChildDetailAST.getType() != TokenTypes.DOT) {
			return;
		}

		FullIdent fullIdent = FullIdent.createFullIdent(firstChildDetailAST);

		if (!Objects.equals(fullIdent.getText(), "JSONUtil.put")) {
			return;
		}

		DetailAST elistDetailAST = methodCallDetailAST.findFirstToken(
			TokenTypes.ELIST);

		if ((elistDetailAST.getChildCount() != 1) ||
			_isLambdaOrMethodReference(elistDetailAST.getFirstChild())) {

			return;
		}

		DetailAST parentDetailAST = methodCallDetailAST.getParent();

		if (parentDetailAST.getType() != TokenTypes.DOT) {
			return;
		}

		parentDetailAST = parentDetailAST.getParent();

		if (parentDetailAST.getType() != TokenTypes.METHOD_CALL) {
			return;
		}

		DetailAST nextSiblingDetailAST = methodCallDetailAST.getNextSibling();

		if ((nextSiblingDetailAST.getType() != TokenTypes.IDENT) ||
			!Objects.equals(nextSiblingDetailAST.getText(), "put")) {

			return;
		}

		elistDetailAST = parentDetailAST.findFirstToken(TokenTypes.ELIST);

		if (_isLambdaOrMethodReference(elistDetailAST.getFirstChild())) {
			return;
		}

		log(methodCallDetailAST, _MSG_USE_JSON_UTIL_PUT_ALL);
	}

	private void _checkPutCalls(
		DetailAST assignDetailAST, DetailAST detailAST, FullIdent fullIdent,
		String variableName) {

		while (detailAST != null) {
			FullIdent putCallFullIdent = getMethodCallFullIdent(
				detailAST, variableName, "put");

			if (putCallFullIdent != null) {
				for (DetailAST elistDetailAST :
						getAllChildTokens(detailAST, true, TokenTypes.ELIST)) {

					if (containsVariableName(
							elistDetailAST, variableName, false)) {

						return;
					}
				}

				log(
					assignDetailAST, _MSG_USE_JSON_UTIL_PUT,
					fullIdent.getText(), fullIdent.getLineNo(),
					variableName + ".put", putCallFullIdent.getLineNo(),
					"JSONUtil.put");
			}

			if (containsVariableName(detailAST, variableName, true)) {
				return;
			}

			detailAST = detailAST.getNextSibling();
		}
	}

	private void _checkPutCallsToInclude(
		DetailAST assignDetailAST, DetailAST detailAST,
		FullIdent jsonUtilPutCallFullIdent, String variableName) {

		if (detailAST == null) {
			return;
		}

		FullIdent putCallFullIdent = getMethodCallFullIdent(
			detailAST, variableName, "put");

		if (putCallFullIdent == null) {
			return;
		}

		for (DetailAST elistDetailAST :
				getAllChildTokens(detailAST, true, TokenTypes.ELIST)) {

			if (containsVariableName(elistDetailAST, variableName, false)) {
				return;
			}
		}

		log(
			assignDetailAST, _MSG_INCLUDE_JSON_UTIL_PUT,
			putCallFullIdent.getText(), putCallFullIdent.getLineNo(),
			jsonUtilPutCallFullIdent.getText(),
			jsonUtilPutCallFullIdent.getLineNo());
	}

	private void _checkStringValueOfCalls(DetailAST detailAST) {
		DetailAST firstChildDetailAST = detailAST.getFirstChild();

		if (firstChildDetailAST.getType() != TokenTypes.DOT) {
			return;
		}

		FullIdent fullIdent = FullIdent.createFullIdent(firstChildDetailAST);

		if (!Objects.equals(fullIdent.getText(), "String.valueOf")) {
			return;
		}

		DetailAST elistDetailAST = detailAST.findFirstToken(TokenTypes.ELIST);

		if (elistDetailAST == null) {
			return;
		}

		firstChildDetailAST = elistDetailAST.getFirstChild();

		if ((firstChildDetailAST == null) ||
			(firstChildDetailAST.getType() != TokenTypes.EXPR)) {

			return;
		}

		firstChildDetailAST = firstChildDetailAST.getFirstChild();

		if ((firstChildDetailAST == null) ||
			(firstChildDetailAST.getType() != TokenTypes.METHOD_CALL)) {

			return;
		}

		List<DetailAST> methodCallDetailASTs = getAllChildTokens(
			firstChildDetailAST, true, TokenTypes.METHOD_CALL);

		if (methodCallDetailASTs.isEmpty()) {
			firstChildDetailAST = firstChildDetailAST.getFirstChild();

			if (firstChildDetailAST.getType() != TokenTypes.DOT) {
				return;
			}

			fullIdent = FullIdent.createFullIdent(firstChildDetailAST);

			if (Objects.equals(fullIdent.getText(), "JSONUtil.put") ||
				Objects.equals(fullIdent.getText(), "JSONUtil.putAll")) {

				log(detailAST, _MSG_USE_JSON_UTIL_TO_STRING_1);
			}

			return;
		}

		List<String> chainedMethodNames = new ArrayList<>();

		for (DetailAST methodCallDetailAST : methodCallDetailASTs) {
			DetailAST dotDetailAST = methodCallDetailAST.findFirstToken(
				TokenTypes.DOT);

			if (dotDetailAST != null) {
				List<DetailAST> childMethodCallDetailASTs = getAllChildTokens(
					dotDetailAST, false, TokenTypes.METHOD_CALL);

				if (!childMethodCallDetailASTs.isEmpty()) {
					continue;
				}
			}

			BaseCheck.ChainInformation chainInformation = getChainInformation(
				methodCallDetailAST);

			chainedMethodNames = chainInformation.getMethodNames();
		}

		for (String chainedMethodName : chainedMethodNames) {
			if (!chainedMethodName.equals("put") &&
				!chainedMethodName.equals("putAll")) {

				return;
			}
		}

		DetailAST methodCallDetailAST = methodCallDetailASTs.get(
			methodCallDetailASTs.size() - 1);

		firstChildDetailAST = methodCallDetailAST.getFirstChild();

		if (firstChildDetailAST.getType() != TokenTypes.DOT) {
			return;
		}

		fullIdent = FullIdent.createFullIdent(firstChildDetailAST);

		String methodCall = fullIdent.getText();

		if (methodCall.startsWith("JSONUtil.")) {
			log(detailAST, _MSG_USE_JSON_UTIL_TO_STRING_1);
		}
	}

	private void _checkToJSONArrayCalls(
		DetailAST assignDetailAST, DetailAST detailAST, String variableName) {

		if ((detailAST == null) ||
			(detailAST.getType() != TokenTypes.LITERAL_FOR) ||
			!_isExceptionAllowed(detailAST)) {

			return;
		}

		DetailAST forEachClauseDetailAST = detailAST.findFirstToken(
			TokenTypes.FOR_EACH_CLAUSE);

		if (forEachClauseDetailAST == null) {
			return;
		}

		DetailAST variableDefinitionDetailAST =
			forEachClauseDetailAST.findFirstToken(TokenTypes.VARIABLE_DEF);

		String typeName = getTypeName(variableDefinitionDetailAST, false);

		typeName = typeName.substring(
			typeName.lastIndexOf(CharPool.PERIOD) + 1);

		if (Character.isLowerCase(typeName.charAt(0))) {
			return;
		}

		DetailAST exprDetailAST = forEachClauseDetailAST.findFirstToken(
			TokenTypes.EXPR);

		if (containsVariableName(exprDetailAST, variableName, false) ||
			!_isArrayOrCollection(exprDetailAST.getFirstChild())) {

			return;
		}

		DetailAST slistDetailAST = detailAST.findFirstToken(TokenTypes.SLIST);

		if ((slistDetailAST == null) || (slistDetailAST.getChildCount() != 3)) {
			return;
		}

		DetailAST firstChildDetailAST = slistDetailAST.getFirstChild();

		if (firstChildDetailAST.getType() != TokenTypes.EXPR) {
			return;
		}

		firstChildDetailAST = firstChildDetailAST.getFirstChild();

		if (firstChildDetailAST.getType() != TokenTypes.METHOD_CALL) {
			return;
		}

		FullIdent fullIdent = FullIdent.createFullIdent(
			firstChildDetailAST.getFirstChild());

		if (!Objects.equals(fullIdent.getText(), variableName + ".put")) {
			return;
		}

		DetailAST elistDetailAST = firstChildDetailAST.findFirstToken(
			TokenTypes.ELIST);

		if (elistDetailAST.getChildCount() != 1) {
			return;
		}

		firstChildDetailAST = elistDetailAST.getFirstChild();

		if (containsVariableName(firstChildDetailAST, variableName, false) ||
			_isLambdaOrMethodReference(firstChildDetailAST)) {

			return;
		}

		DetailAST childDetailAST = firstChildDetailAST.getFirstChild();
		String loopVariableName = getName(variableDefinitionDetailAST);

		if ((childDetailAST.getType() == TokenTypes.IDENT) &&
			loopVariableName.equals(childDetailAST.getText())) {

			return;
		}

		for (DetailAST identDetailAST :
				getAllChildTokens(
					firstChildDetailAST, true, TokenTypes.IDENT)) {

			DetailAST parentDetailAST = identDetailAST.getParent();

			if ((parentDetailAST.getType() == TokenTypes.METHOD_CALL) ||
				((parentDetailAST.getType() == TokenTypes.DOT) &&
				 !equals(parentDetailAST.getFirstChild(), identDetailAST))) {

				continue;
			}

			String name = identDetailAST.getText();

			if (Character.isUpperCase(name.charAt(0)) ||
				name.equals(loopVariableName) ||
				name.startsWith(StringPool.UNDERLINE)) {

				continue;
			}

			if (!_isEffectivelyFinal(identDetailAST, name)) {
				return;
			}
		}

		log(assignDetailAST, _MSG_USE_JSON_UTIL_TO_JSON_ARRAY, variableName);
	}

	private void _checkToJSONStringCalls(DetailAST detailAST) {
		if (!StringUtil.equals("toJSONString", getMethodName(detailAST))) {
			return;
		}

		List<DetailAST> methodCallDetailASTs = getAllChildTokens(
			detailAST, true, TokenTypes.METHOD_CALL);

		if (methodCallDetailASTs.size() == 1) {
			DetailAST methodCallDetailAST = methodCallDetailASTs.get(0);

			DetailAST firstChildDetailAST = methodCallDetailAST.getFirstChild();

			if ((firstChildDetailAST != null) &&
				(firstChildDetailAST.getType() == TokenTypes.IDENT) &&
				_isJSONTypeMethodCall(
					detailAST, getMethodName(methodCallDetailAST))) {

				log(detailAST, _MSG_USE_JSON_UTIL_TO_STRING_2);
			}

			return;
		}

		if (ArrayUtil.contains(
				_VARIABLE_TYPE_NAMES,
				getVariableTypeName(
					detailAST, getVariableName(detailAST), false)) ||
			_isJSONUtilCall(detailAST)) {

			log(detailAST, _MSG_USE_JSON_UTIL_TO_STRING_2);
		}
	}

	private void _checkToStringCall(
		DetailAST assignDetailAST, DetailAST detailAST, String methodName,
		String variableName) {

		if (!TokenUtil.isOfType(
				detailAST, TokenTypes.EXPR, TokenTypes.LITERAL_RETURN,
				TokenTypes.VARIABLE_DEF)) {

			return;
		}

		DetailAST identDetailAST = null;

		for (DetailAST childDetailAST :
				getAllChildTokens(detailAST, true, TokenTypes.IDENT)) {

			if (!variableName.equals(childDetailAST.getText())) {
				continue;
			}

			if (identDetailAST != null) {
				return;
			}

			identDetailAST = childDetailAST;
		}

		if ((identDetailAST == null) ||
			(identDetailAST.getPreviousSibling() != null)) {

			return;
		}

		DetailAST parentDetailAST = identDetailAST.getParent();

		if (parentDetailAST.getType() != TokenTypes.DOT) {
			return;
		}

		DetailAST nextSiblingDetailAST = identDetailAST.getNextSibling();

		if (!Objects.equals(nextSiblingDetailAST.getText(), "toString")) {
			return;
		}

		parentDetailAST = parentDetailAST.getParent();

		if (parentDetailAST.getType() != TokenTypes.METHOD_CALL) {
			return;
		}

		DetailAST elistDetailAST = parentDetailAST.findFirstToken(
			TokenTypes.ELIST);

		if (elistDetailAST.getChildCount() > 0) {
			return;
		}

		while (parentDetailAST != detailAST) {
			if (TokenUtil.isOfType(
					parentDetailAST, TokenTypes.LAMBDA, TokenTypes.LAND,
					TokenTypes.LOR, TokenTypes.OBJBLOCK, TokenTypes.QUESTION)) {

				return;
			}

			parentDetailAST = parentDetailAST.getParent();
		}

		nextSiblingDetailAST = detailAST.getNextSibling();

		while (nextSiblingDetailAST != null) {
			if (containsVariableName(
					nextSiblingDetailAST, variableName, false)) {

				return;
			}

			nextSiblingDetailAST = nextSiblingDetailAST.getNextSibling();
		}

		log(
			assignDetailAST, _MSG_INLINE_JSON_UTIL_TO_STRING, variableName,
			methodName, identDetailAST.getLineNo());
	}

	private FullIdent _getJSONUtilPutCallFullIdent(DetailAST detailAST) {
		while (true) {
			String methodName = getMethodName(detailAST);

			if (!Objects.equals(methodName, "put") &&
				!Objects.equals(methodName, "putAll")) {

				return null;
			}

			DetailAST firstChildDetailAST = detailAST.getFirstChild();

			if (firstChildDetailAST.getType() != TokenTypes.DOT) {
				return null;
			}

			FullIdent fullIdent = FullIdent.createFullIdent(
				firstChildDetailAST);

			if (Objects.equals(fullIdent.getText(), "JSONUtil.put") ||
				Objects.equals(fullIdent.getText(), "JSONUtil.putAll")) {

				return fullIdent;
			}

			detailAST = firstChildDetailAST.getFirstChild();

			if (detailAST.getType() != TokenTypes.METHOD_CALL) {
				return null;
			}
		}
	}

	private DetailAST _getMethodCallDetailAST(
		DetailAST assignDetailAST, DetailAST parentDetailAST) {

		DetailAST firstChildDetailAST = assignDetailAST.getFirstChild();

		DetailAST assignValueDetailAST = null;

		if (parentDetailAST.getType() == TokenTypes.EXPR) {
			assignValueDetailAST = firstChildDetailAST.getNextSibling();
		}
		else {
			assignValueDetailAST = firstChildDetailAST.getFirstChild();
		}

		if ((assignValueDetailAST != null) &&
			(assignValueDetailAST.getType() == TokenTypes.METHOD_CALL)) {

			return assignValueDetailAST;
		}

		return null;
	}

	private boolean _isArrayOrCollection(DetailAST detailAST) {
		if (detailAST.getType() == TokenTypes.METHOD_CALL) {
			String methodName = getMethodName(detailAST);

			return !methodName.endsWith("JSONArray");
		}

		if (detailAST.getType() != TokenTypes.IDENT) {
			return false;
		}

		String typeName = getVariableTypeName(
			detailAST, detailAST.getText(), false);

		typeName = typeName.substring(
			typeName.lastIndexOf(CharPool.PERIOD) + 1);

		if (typeName.endsWith("[]")) {
			return !Character.isLowerCase(typeName.charAt(0));
		}

		return ArrayUtil.contains(_COLLECTION_TYPE_NAMES, typeName);
	}

	private boolean _isEffectivelyFinal(DetailAST identDetailAST, String name) {
		DetailAST variableDefinitionDetailAST = getVariableDefinitionDetailAST(
			identDetailAST, name, false);

		if (variableDefinitionDetailAST == null) {
			return false;
		}

		for (DetailAST variableCallerDetailAST :
				getVariableCallerDetailASTs(
					variableDefinitionDetailAST, name)) {

			DetailAST parentDetailAST = variableCallerDetailAST.getParent();

			if (TokenUtil.isOfType(
					parentDetailAST, TokenTypes.DEC, TokenTypes.INC,
					TokenTypes.POST_DEC, TokenTypes.POST_INC) ||
				(TokenUtil.isOfType(
					parentDetailAST, ASSIGNMENT_OPERATOR_TOKEN_TYPES) &&
				 equals(
					 parentDetailAST.getFirstChild(),
					 variableCallerDetailAST))) {

				return false;
			}
		}

		return true;
	}

	private boolean _isExceptionAllowed(DetailAST detailAST) {
		DetailAST parentDetailAST = getParentWithTokenType(
			detailAST, TokenTypes.CTOR_DEF, TokenTypes.INSTANCE_INIT,
			TokenTypes.LAMBDA, TokenTypes.METHOD_DEF, TokenTypes.STATIC_INIT);

		if (parentDetailAST == null) {
			return false;
		}

		if (parentDetailAST.getType() == TokenTypes.LAMBDA) {
			parentDetailAST = parentDetailAST.getParent();

			if (parentDetailAST.getType() == TokenTypes.EXPR) {
				parentDetailAST = parentDetailAST.getParent();
			}

			if (parentDetailAST.getType() != TokenTypes.ELIST) {
				return false;
			}

			return Objects.equals(
				getMethodName(parentDetailAST.getParent()), "put");
		}

		DetailAST literalThrowsDetailAST = parentDetailAST.findFirstToken(
			TokenTypes.LITERAL_THROWS);

		if (literalThrowsDetailAST == null) {
			return false;
		}

		for (DetailAST identDetailAST :
				getAllChildTokens(
					literalThrowsDetailAST, false, TokenTypes.IDENT)) {

			if (Objects.equals(identDetailAST.getText(), "Exception") ||
				Objects.equals(identDetailAST.getText(), "Throwable")) {

				return true;
			}
		}

		return false;
	}

	private boolean _isJSONFactoryMethodCall(
		DetailAST detailAST, String jsonFactoryMethodName, String methodName) {

		if (methodName.equals("JSONFactoryUtil." + jsonFactoryMethodName)) {
			return true;
		}

		if (!methodName.endsWith("." + jsonFactoryMethodName)) {
			return false;
		}

		String variableName = StringUtil.removeLast(
			methodName, "." + jsonFactoryMethodName);

		return Objects.equals(
			getVariableTypeName(detailAST, variableName, false), "JSONFactory");
	}

	private boolean _isJSONTypeMethodCall(
		DetailAST detailAST, String methodName) {

		if (Validator.isNull(methodName)) {
			return false;
		}

		DetailAST parentDetailAST = getParentWithTokenType(
			detailAST, TokenTypes.OBJBLOCK);

		List<DetailAST> childDetailASTs = getAllChildTokens(
			parentDetailAST, false, TokenTypes.METHOD_DEF);

		for (DetailAST childDetailAST : childDetailASTs) {
			if (StringUtil.equals(getName(childDetailAST), methodName) &&
				ArrayUtil.contains(
					_VARIABLE_TYPE_NAMES, getTypeName(childDetailAST, false))) {

				return true;
			}
		}

		return false;
	}

	private boolean _isJSONUtilCall(DetailAST detailAST) {
		if (detailAST.getChildCount() == 0) {
			return false;
		}

		DetailAST firstChildDetailAST = detailAST.getFirstChild();

		if (firstChildDetailAST.getType() == TokenTypes.DOT) {
			FullIdent fullIdent = FullIdent.createFullIdent(
				firstChildDetailAST);

			String methodCall = fullIdent.getText();

			if (methodCall.startsWith("JSONUtil.")) {
				return true;
			}
		}

		return _isJSONUtilCall(firstChildDetailAST);
	}

	private boolean _isLambdaOrMethodReference(DetailAST detailAST) {
		if (detailAST == null) {
			return false;
		}

		if (TokenUtil.isOfType(detailAST, TokenTypes.LAMBDA) ||
			TokenUtil.isOfType(
				detailAST.getFirstChild(), TokenTypes.LAMBDA,
				TokenTypes.METHOD_REF)) {

			return true;
		}

		return false;
	}

	private static final String[] _COLLECTION_TYPE_NAMES = {
		"ArrayDeque", "ArrayList", "Collection", "CopyOnWriteArrayList",
		"CopyOnWriteArraySet", "Deque", "HashSet", "LinkedHashSet",
		"LinkedList", "List", "NavigableSet", "Queue", "Set", "SortedSet",
		"TreeSet"
	};

	private static final String _MSG_INCLUDE_JSON_UTIL_PUT =
		"json.util.put.include";

	private static final String _MSG_INLINE_JSON_UTIL_TO_STRING =
		"json.util.to.string.inline";

	private static final String _MSG_USE_JSON_UTIL_PUT = "json.util.put.use";

	private static final String _MSG_USE_JSON_UTIL_PUT_ALL =
		"json.util.put.all.use";

	private static final String _MSG_USE_JSON_UTIL_TO_JSON_ARRAY =
		"json.util.to.json.array.use";

	private static final String _MSG_USE_JSON_UTIL_TO_STRING_1 =
		"json.util.to.string.use.1";

	private static final String _MSG_USE_JSON_UTIL_TO_STRING_2 =
		"json.util.to.string.use.2";

	private static final String[] _VARIABLE_TYPE_NAMES = {
		"JSONArray", "JSONObject"
	};

}