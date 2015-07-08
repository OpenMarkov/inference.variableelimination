/*
 * Copyright 2011 CISIAD, UNED, Spain
 *
 * Licensed under the European Union Public Licence, version 1.1 (EUPL)
 *
 * Unless required by applicable law, this code is distributed
 * on an "AS IS" basis, WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.inference.variableElimination;

/** @author mluque */
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.inference.InferenceAlgorithm;
import org.openmarkov.core.inference.InferenceAlgorithmBNTest;
import org.openmarkov.core.model.network.ProbNet;

public class VariableEliminationBNTest extends InferenceAlgorithmBNTest {

	@Override
	public InferenceAlgorithm buildInferenceAlgorithm(ProbNet probNet) 
			throws NotEvaluableNetworkException {
		
		return new VariableEliminationCore(probNet, null, null);
	}

	

	
		
}
