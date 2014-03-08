/*
* Copyright 2011 CISIAD, UNED, Spain
*
* Licensed under the European Union Public Licence, version 1.1 (EUPL)
*
* Unless required by applicable law, this code is distributed
* on an "AS IS" basis, WITHOUT WARRANTIES OF ANY KIND.
*/

package org.openmarkov.inference.variableEliminationDAN;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.InvalidStateException;
import org.openmarkov.core.exception.NodeNotFoundException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NormalizeNullVectorException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.ProbNodeNotFoundException;
import org.openmarkov.core.exception.UnexpectedInferenceException;
import org.openmarkov.core.exception.WrongCriterionException;
import org.openmarkov.core.exception.WrongGraphStructureException;
import org.openmarkov.core.inference.PartialOrderDAN;
import org.openmarkov.core.inference.heuristic.EliminationHeuristic;
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.MarkovDecisionNetwork;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.ProbNetOperations;
import org.openmarkov.core.model.network.ProbNode;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
import org.openmarkov.inference.variableElimination.VariableElimination;
import org.openmarkov.inference.variableElimination.VariableElimination.InferencePurpose;
import org.openmarkov.inference.variableElimination.VariableElimination.InferenceState;

/**
 * @author mluque
 *
 */

import org.openmarkov.core.model.network.State;

public class VariableEliminationDAN extends VariableElimination {

	private GSDAG gsdag;

	/**
	 * @param probNet
	 * @throws NotEvaluableNetworkException
	 * @throws ProbNodeNotFoundException 
	 * @throws NodeNotFoundException 
	 * @throws IncompatibleEvidenceException 
	 * @throws WrongCriterionException 
	 * @throws NonProjectablePotentialException 
	 */
	public VariableEliminationDAN(ProbNet probNet)
			throws NotEvaluableNetworkException, ProbNodeNotFoundException, NodeNotFoundException, NonProjectablePotentialException, WrongCriterionException, IncompatibleEvidenceException {
		super(symmetrizeTotalOrderConstraints(probNet));
		gsdag = new GSDAG(this.probNet);
	}

	
	//TODO Implement that a chance variable disappears if any of its ascendents disappear, while that a decision
	//node is alive if any of its incoming paths is alive. 
	private static ProbNet symmetrizeTotalOrderConstraints(ProbNet probNet) throws NonProjectablePotentialException, WrongCriterionException, IncompatibleEvidenceException {
		ProbNet newNet;
		Map<Variable,State> dummyStates;
		newNet = probNet.copy();
		
		for (Link link:probNet.getGraph().getLinks())
		{
			Set<State> statesTotalRestriction = link.getStatesRestrictTotally();
			
			if (statesTotalRestriction.size()>0)
			{
				Variable variableA =  ((ProbNode)link.getNode2().getObject()).getVariable();
				
				ProbNode probNodeB = ((ProbNode)link.getNode2().getObject());
				Variable variableB = probNodeB.getVariable();
				
				int numStatesB = variableB.getNumStates();
				State[] newStatesB = new State[numStatesB+1];
				for (int i=0;i<numStatesB;i++){
					State[] oldStatesB = variableB.getStates();
					newStatesB[i] = oldStatesB[i];
				}
				String nameDummyStateB = null;
				try {
					nameDummyStateB = obtainNameDummyStateB(variableA, variableB, numStatesB);
				} catch (InvalidStateException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}
				int indexDummyState = numStatesB;
				//The dummy state is added to the end of the list of states of B
				newStatesB[numStatesB] = new State(nameDummyStateB);
				
				TablePotential oldProbPotential = (TablePotential) probNodeB.getPotentials().get(0).tableProject(null, null);
				double[] newValuesProbPotential = degeneratePotential(statesTotalRestriction,oldProbPotential,variableA,variableB,newStatesB);
			
				
				TablePotential oldRestrictionPotential = (TablePotential) link.getRestrictionsPotential().tableProject(null, null);
				double[] newValuesRestrictionPotential = degeneratePotential(statesTotalRestriction,oldRestrictionPotential,variableA,variableB,newStatesB);
				
				variableB.setStates(newStatesB);
				TablePotential newProbPotential = new TablePotential(oldProbPotential.getVariables(),oldProbPotential.getPotentialRole(),newValuesProbPotential);
				//TablePotential 
			//	(TablePotential) probNodeB.getPotentials().set(0,
				
				
				
			}
		}
		return null;
	}

	private static String obtainNameDummyStateB(Variable variableA, Variable variableB, int numStatesB)
			throws InvalidStateException {
		String prefixCandidateName = "dummyLink"+ variableA + variableB;
		boolean isValidName = false;
		String candidateName = prefixCandidateName;
		int i = 0;
		while (!isValidName){
			int indexCandidateName = variableB.getStateIndex(candidateName);
			isValidName = !((indexCandidateName>=0)&&(indexCandidateName<numStatesB));
			if (!isValidName){
				candidateName = prefixCandidateName + i;
				i = i + 1;
			}
		}
		return candidateName;
	}
		
		
		
		
		/**
		 * @param statesTotalRestriction
		 * @param oldPotential
		 * @param variableB
		 * @param variableB2 
		 * @param newStatesB 
		 * @param indexDummyState2 
		 * @return A new values degenerated from the original potential. The output is prepared to be set as field values in a
		 * TablePotential with the variables in the same order than the original one.
		 * We assume the dummy state will be the last one in variableB.
		 */
		private static double[] degeneratePotential(Set<State> statesTotalRestriction,TablePotential oldPotential,Variable variableA, Variable variableB, State[] newStatesB){
			Map<State,TablePotential> oldPotentials = new HashMap<>();
			List<Variable> newVariables = new ArrayList<>();
			
			Variable newVariableB = new Variable(variableB.getName(),newStatesB);
			
			List<Variable> oldVariables = oldPotential.getVariables();
			
			for (Variable var:oldVariables){
					newVariables.add((var!=variableB)?var:newVariableB);
			}
			
			Set<Integer> indexesStatesTotalRestriction=new HashSet<>();
			
			for (State state:statesTotalRestriction){
				indexesStatesTotalRestriction.add(variableA.getStateIndex(state));
			}		
				
			TablePotential newPotential = new TablePotential(newVariables, oldPotential.getPotentialRole());
			int indexDummyState = newStatesB.length-1;
			
			int numConfigurations = newPotential.getTableSize();
			double [] oldValues = oldPotential.values;
			double [] newValues = new double[numConfigurations];
			int indexVariableA = oldVariables.indexOf(variableA);
			int indexVariableB = oldVariables.indexOf(variableB);
			for (int i=0;i<numConfigurations;i++){
				double auxNewValue;
				int [] conf = newPotential.getConfiguration(i);
				boolean valueBIsDummy = conf[indexVariableB]==indexDummyState;
				if (indexesStatesTotalRestriction.contains(conf[indexVariableA])){
					auxNewValue = valueBIsDummy?1.0:0.0;
				}
				else{
					auxNewValue =  valueBIsDummy?0.0:oldValues[oldPotential.getPosition(conf)];
				}
				newValues[i] = auxNewValue;
			}
				
			return newValues;
		}

	@Override
	protected ProbNet constructCooperPolicyNetwork(ProbNet network, InferencePurpose purpose,
			List<Variable> informationalPredecessors, List<Variable> utilityVariables) {
		return null;
	}
	
	@Override
	protected TablePotential performInference(ProbNet network, InferencePurpose purpose,
			List<Variable> queryVariables, EvidenceCase evidence) throws UnexpectedInferenceException,
			IncompatibleEvidenceException {
		MarkovDecisionNetwork markovNetworkInference = null;
		ProbNet prunedProbNet = null;
		List<TablePotential> projectedTablePotentials;
		TablePotential posteriorProbOrUtil = null;
		List<TablePotential> constantPotentials;

		prunedProbNet = network;

		try {
			projectedTablePotentials = prunedProbNet.tableProjectPotentials(evidence);
		} catch (NonProjectablePotentialException | WrongCriterionException e1) {
			throw new IncompatibleEvidenceException("Unexpected inference exception :"
					+ e1.getMessage());
		}

		// Remove constant potentials
		constantPotentials = removeConstantPotentials(projectedTablePotentials, purpose);
		
		// Build equivalent Markov network by projecting the potentials of the ProbNet according to the evidence 
		try {
			markovNetworkInference = new MarkovDecisionNetwork(prunedProbNet, projectedTablePotentials,true);
		} catch (WrongGraphStructureException e) {
			throw new UnexpectedInferenceException(e.getMessage());
		}
		GSDAGNode sink = (GSDAGNode) gsdag.sink;
		
		sink.setPotentials(markovNetworkInference);
		
		performInferenceInGSDAGNode(sink, purpose,queryVariables,evidence, constantPotentials);
			
		posteriorProbOrUtil = calculatePosteriorProbOrUtil(purpose,markovNetworkInference,((GSDAGNode) gsdag.root).getPosteriorUtility(),constantPotentials,queryVariables);
		
		return posteriorProbOrUtil;
		
	}
	
	
	/**
	 * This method has been designed to be used in both states: PRERESOLUTION
	 * and POSTRESOLUTION. It implements the basic variable elimination scheme.
	 * In PRESOLUTION state it computes the optimized policies and the global
	 * utility. In POSTRESOLUTION state it calculates the posterior
	 * probabilities and utilities.
	 * 
	 * @param network
	 * @param constantPotentials 
	 * @throws WrongCriterionException
	 */
	private void performInferenceInGSDAGNode(GSDAGNode gsdagNode,InferencePurpose purpose,
			List<Variable> queryVariables, EvidenceCase evidence, List<TablePotential> constantPotentials)
			throws UnexpectedInferenceException, IncompatibleEvidenceException {
		
		switch (gsdagNode.type) {
		case BRANCH:
			gsdagNode.setEvaluated(collectResultPotentialsFromChildren());
			break;
		case CHANCE:
		case DECISION:
			List<Variable> variablesToEliminate = new ArrayList<Variable>();
			// Build list of variables to eliminate
			for (ProbNode probNode : gsdagNode.getProbNodes()) {
				variablesToEliminate.add(probNode.getVariable());
			}
		
			variablesToEliminate.removeAll(queryVariables);
		
			MarkovDecisionNetwork potentials = gsdagNode.getPotentials();
			gsdagNode.setPosteriorUtility(performVariableEliminationScheme(purpose, queryVariables, evidence,
				constantPotentials, conditioningVariables, variablesToEliminate, potentials));
			gsdagNode.setEvaluated(true);
		}
		
		for(SkeletonNode parent:gsdagNode.getParents()){
			GSDAGNode gsdagNodeParent = (GSDAGNode) parent;
			gsdagNodeParent.setPotentials((MarkovDecisionNetwork) gsdagNode.getPotentials().copy());
			performInferenceInGSDAGNode(gsdagNodeParent,purpose,queryVariables,evidence,constantPotentials);
		}
			
	}

	private boolean collectResultPotentialsFromChildren() {
		return false;
	}


}
