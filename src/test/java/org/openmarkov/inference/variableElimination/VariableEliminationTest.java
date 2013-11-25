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
import static org.junit.Assert.assertEquals;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import org.junit.Before;
import org.junit.Test;
import org.openmarkov.core.exception.ConstraintViolationException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.ParserException;
import org.openmarkov.core.exception.ProbNodeNotFoundException;
import org.openmarkov.core.inference.InferenceAlgorithm;
import org.openmarkov.core.inference.InferenceAlgorithmTests;
import org.openmarkov.core.inference.heuristic.EliminationHeuristic;
import org.openmarkov.core.inference.heuristic.HeuristicFactory;
import org.openmarkov.core.model.network.NetsFactory;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.UniformPotential;
import org.openmarkov.inference.heuristic.simpleElimination.SimpleElimination;


public class VariableEliminationTest extends InferenceAlgorithmTests {
	
	// Initialization
	@Before
	public void setUp() throws Exception {

		super.setUp();
		maxError = 1E-6;
	}

	
	@Override
	public InferenceAlgorithm buildInferenceAlgorithm(ProbNet probNet) throws NotEvaluableNetworkException {
		
		InferenceAlgorithm inferenceAlgorithm = new VariableElimination(probNet);
		inferenceAlgorithm.setHeuristicFactory(new HeuristicFactory() {
			
			@Override
			public EliminationHeuristic getHeuristic(ProbNet probNet, List<List<Variable>> variables) {
				return new SimpleElimination(probNet, variables);
			}
		});
		return inferenceAlgorithm;
	}

	
	/**
	 * Test for diagnosis problem
	 * @throws ParserException
	 * @throws IOException
	 * @throws FileNotFoundException
	 * @throws ProbNodeNotFoundException
	 * @throws ConstraintViolationException
	 * @throws NotEvaluableNetworkException
	 */
	@Test
	public void testImposePoliciesIDDiagnosisProblem()
			throws FileNotFoundException,
			IOException, ParserException, ProbNodeNotFoundException,
			ConstraintViolationException, NotEvaluableNetworkException {
		ProbNet network;
		
		network = NetsFactory.createInfluenceDiagramDiagnosisProblem();
		addUniformPolicy(network,"D");	
		InferenceAlgorithm algorithm = buildInferenceAlgorithm(network);
		
		try {
			// test max expected utility
			Double meuEvaluation = algorithm.getGlobalUtility().values[0];
			assertEquals(90.2, meuEvaluation, maxError);
		} catch (Exception e) {
			printExceptionAndFailIfImplemented(e);
		}
	}
		
	
	private void addUniformPolicy(ProbNet network, String nameDecision) throws ProbNodeNotFoundException {
		ArrayList<Variable> variables;
		Potential potentialD;
		
		Variable variableD = network.getVariable(nameDecision);
		variables = new ArrayList<>();
		variables.add(variableD);
		potentialD = new UniformPotential(variables,PotentialRole.POLICY);
		network.addPotential(potentialD);
	}
	
}
