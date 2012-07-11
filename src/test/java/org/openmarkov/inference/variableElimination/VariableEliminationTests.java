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
import static org.junit.Assert.*;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;

import org.junit.Before;
import org.junit.Test;
import org.openmarkov.core.exception.ConstraintViolationException;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.InvalidStateException;
import org.openmarkov.core.exception.NotEnoughMemoryException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.ParserException;
import org.openmarkov.core.exception.ProbNodeNotFoundException;
import org.openmarkov.core.inference.InferenceAlgorithm;
import org.openmarkov.core.inference.InferenceAlgorithmTests;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.NetsFactory;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.TablePotential;

public class VariableEliminationTests extends InferenceAlgorithmTests {

	private final double maxError = 1E-6;

	static double prevalence = 0.91;

	static double sensitivity = 0.95;
	static double specificity = 0.8;

	// Bayesian network with two nodes (X and Y) and a link X -> Y
	ProbNet probNetXY;
	// Bayesian network with three nodes (A, B and C) and two links A -> B and A
	// -> C
	ProbNet probNetABC;

	private ProbNet iDDiagnosisProblem;
	private ProbNet iDUniformDiagnosisProblem;
	private ProbNet iDDecisionTestProblemWithoutSV;
	private ProbNet iDDecisionTestProblemWithSV;

	private ProbNet probNetXYZ;

	// Initialization
	/*@Before
	public void setUp() throws Exception {

		probNetXY = NetsFactory.createBayesianNetworkXY(prevalence,
				sensitivity, specificity);
		probNetABC = NetsFactory.createBayesianNetworkABC();
		probNetXYZ = NetsFactory.createBayesianNetworkXYZ(prevalence,
				sensitivity, specificity, 0.86, 0.89);
		iDDiagnosisProblem = NetsFactory
				.createInfluenceDiagramDiagnosisProblem();
		iDUniformDiagnosisProblem = NetsFactory
				.createUniformInfluenceDiagramDiagnosisProblem();
		iDDecisionTestProblemWithoutSV = NetsFactory
				.createInfluenceDiagramDecisionTestProblemWithoutSV(0.07, 0.91,
						0.97);
		iDDecisionTestProblemWithSV = NetsFactory
				.createInfluenceDiagramDecisionTestProblem(0.07, 0.91, 0.97);
	}*/

	
	/*
	 * public void testsProbNetXY() throws Exception{
	 * 
	 * testAPrioriProbabilitiesProbNetXY();
	 * testAPosterioriProbabilitiesProbNetABC();
	 * 
	 * }
	 */



	@Override
	public InferenceAlgorithm buildInferenceAlgorithm(ProbNet probNet) throws NotEvaluableNetworkException {
		
		return new VariableElimination(probNet);
	}

}
