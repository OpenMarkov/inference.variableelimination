/*
 * Copyright 2015 CISIAD, UNED, Spain
 *
 * Licensed under the European Union Public Licence, version 1.1 (EUPL)
 *
 * Unless required by applicable law, this code is distributed
 * on an "AS IS" basis, WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.inference.variableElimination;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.openmarkov.core.exception.CostEffectivenessException;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.PotentialOperationException;
import org.openmarkov.core.exception.UnexpectedInferenceException;
import org.openmarkov.core.exception.WrongCriterionException;
import org.openmarkov.core.inference.InferenceAlgorithm;
import org.openmarkov.core.inference.MulticriteriaOptions.Type;
import org.openmarkov.core.inference.heuristic.EliminationHeuristic;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.Intervention;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.PotentialOperations;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
import org.openmarkov.inference.variableElimination.action.CRemoveBCChanceVariable;
import org.openmarkov.inference.variableElimination.action.CRemoveBCDecisionVariable;
import org.openmarkov.inference.variableElimination.action.CRemoveUCChanceVariableEdit;
import org.openmarkov.inference.variableElimination.action.CRemoveUCDecisionVariableEdit;
import org.openmarkov.inference.variableElimination.action.CRemoveVariableEdit;
import org.openmarkov.inference.variableElimination.action.CreatePotentialUtility;
import org.openmarkov.inference.variableElimination.operation.CEPotentialOperation;

/**
 * Essential variable elimination algorithm for Bayesian networks and influence diagrams.
 * @author Manuel Arias
 */
public class VariableEliminationCore extends InferenceAlgorithm{

	// Attributes
	/** Control of the algorithm execution. The class is a states machine with two states and only one transition. */
	private boolean hasBeenEvaluated;
	
	/** Decision variables with their policies. */
	private Map<Variable, TablePotential> optimalStrategy;	
	
    /** In case of decision variables, the last utility is used to update the strategy. */
    private TablePotential lastUtility;
    
    private boolean isBiCriteria;
    
    private boolean firstDecisionReached;

	private EliminationHeuristic heuristic;
	
	/** Minimum threshold by default. */
	protected static final double defLambdaMin = 0.0;
	
	/** Higher threshold by default. */
	protected static final double defLambdaMax = Double.POSITIVE_INFINITY;
	
	/** Minimum threshold applicable to this case. */
	protected double lambdaMin;
	
	/** Higher threshold applicable to this case. */
	protected double lambdaMax;
	
    // Constructors
    /**
     * @param probNet is a Markov decision network. <code>ProbNet</code>
     * @param heuristic. <code>EliminationHeuristic</code>
     * @param variablesToEliminate. <code>ArrayList</code> of <code>ArrayList</code> of <code>Variable</code> 
     * @throws NotEvaluableNetworkException 
     */
    public VariableEliminationCore(
    		ProbNet probNet,
            EliminationHeuristic heuristic,
            List<List<Variable>> variablesToEliminate) 
            		throws NotEvaluableNetworkException {
    	
        super(probNet); // pointer to the original network.
        
        checkConditionsToBegin(variablesToEliminate, heuristic);

        this.heuristic = heuristic;
        
        pNESupport = this.probNet.getPNESupport();
        pNESupport.addUndoableEditListener(heuristic);

        isBiCriteria = this.probNet.getInferenceOptions().getMultiCriteriaOptions().
        		getMulticriteriaType() == Type.COST_EFFECTIVENESS;

        if (isBiCriteria) {
        	lambdaMin = defLambdaMin;
        	lambdaMax = defLambdaMax;
        }

        optimalStrategy = new HashMap<Variable, TablePotential>();
    }

	/**
     * @param probNet. <code>ProbNet</code>
     * @param heuristic. <code>EliminationHeuristic</code>
     * @param variablesToEliminate. <code>List</code> of . <code>Variable</code>s
     * @param lambdaMin. <code>double</code>
     * @param lambdaMax. <code>double</code>
     * @throws NotEvaluableNetworkException 
     */
    public VariableEliminationCore(
    		ProbNet probNet,
            EliminationHeuristic heuristic,
            List<List<Variable>> variablesToEliminate,
            double lambdaMin,
            double lambdaMax) 
            		throws NotEvaluableNetworkException {
    	
    	this(probNet, heuristic, variablesToEliminate);
        if (isBiCriteria) {
        	this.lambdaMin = lambdaMin;
        	this.lambdaMax = lambdaMax;
        }
    }
    	
	// Methods
    public void performVariableElimination() 
    		throws UnexpectedInferenceException {

    	if (!hasBeenEvaluated) {
    		Variable variableToEliminate;
    		while ((variableToEliminate = heuristic.getVariableToDelete()) != null) {
    			try {
    				eliminateVariable(variableToEliminate);
    			} catch (NotEvaluableNetworkException e) {
    				throw new UnexpectedInferenceException(e.getMessage());
    			}
    		}
    		hasBeenEvaluated = true;
    	}
    }

    /**
     * @param variableToDelete
     * @throws NotEvaluableNetworkException 
     */
    private void eliminateVariable(Variable variableToDelete) 
            		throws NotEvaluableNetworkException {

        NodeType nodeType = probNet.getNode(variableToDelete).getNodeType();
        CRemoveVariableEdit edit = null;
        
        if (nodeType == NodeType.CHANCE) { // Remove chance variable
        	if (isBiCriteria && firstDecisionReached) { // Cost-effectiveness chance variable
        		edit = new CRemoveBCChanceVariable(probNet, variableToDelete);
        	}
        	else { // Unicriteria chance variable 
                edit = new CRemoveUCChanceVariableEdit(probNet, variableToDelete);        		
        	}
        } else { // Remove decision variable
        	if (isBiCriteria) { // Cost-effectiveness decision variable
        		if (!firstDecisionReached) { // Convert to Cost-effectiveness network
        			firstDecisionReached = true;
        			createCEDataStructures();
        		}
        		edit = new CRemoveBCDecisionVariable(probNet, variableToDelete, optimalStrategy);
        	}
        	else { // Unicriteria decision variable 
        		edit = new CRemoveUCDecisionVariableEdit(probNet, variableToDelete);
        	}
        }

        try {
        	pNESupport.doEdit(edit);
        	updateStategy(edit, variableToDelete, nodeType);
        	setLastUtilityAndUpdateWithConstantUtilitiesIfNecessary(edit);
        	
        } catch (DoEditException | NonProjectablePotentialException | WrongCriterionException e) {
            e.printStackTrace();  
        }
    }
    
    public Map<? extends Variable, ? extends Potential> getStrategy() {
        return optimalStrategy;
    }

	public Intervention getOptimalStrategy()
			throws IncompatibleEvidenceException, UnexpectedInferenceException {

		performVariableElimination();
		Intervention[] interventions = lastUtility.interventions;
		return interventions != null ? interventions[0] : null;
	}

	public Potential getOptimizedPolicy(Variable decisionVariable)
			throws IncompatibleEvidenceException, UnexpectedInferenceException {

		performVariableElimination();
		return (Potential)optimalStrategy.get(decisionVariable);
	}

	public Potential getExpectedUtilities(Variable decisionVariable)
			throws IncompatibleEvidenceException, UnexpectedInferenceException {

		performVariableElimination();
		return getIndividualProbabilityOrUtility(decisionVariable);
	}

	public TablePotential getGlobalUtility()
			throws IncompatibleEvidenceException, UnexpectedInferenceException {

		performVariableElimination();
		return lastUtility;
	}

	public Map<Variable, TablePotential> getProbsAndUtilities()
			throws IncompatibleEvidenceException, UnexpectedInferenceException {

		performVariableElimination();
		
		List<Variable> interestVariables = probNet.getVariables();
		Map<Variable, TablePotential> individualProbabilities = new HashMap<Variable, TablePotential>();

		for (Variable variable : interestVariables) {
			individualProbabilities.put(variable,
					getIndividualProbabilityOrUtility(variable));
		}
		return individualProbabilities;
	}

	/**
	 * @param variable
	 * @return A <code>TablePotential</code> whose unique variable is the received variable. 
	 * @throws UnexpectedInferenceException 
	 */
	private TablePotential getIndividualProbabilityOrUtility(Variable variable) throws UnexpectedInferenceException {
		
		Node node = probNet.getNode(variable);
		if (node == null) {
			throw new UnexpectedInferenceException("Variable " + variable.getName() + " does not exists in the network.");
		}
		
		TablePotential individualProbabilityOrUtility = null;
		if (node.getNodeType() == NodeType.CHANCE) { // Calculate the probability.
			individualProbabilityOrUtility = getIndividualProbabilityOrUtilityForChanceVariable(variable);
		} else { // Calculate the utility.
			// TODO Uncomment
//			individualProbabilityOrUtility = getIndividualUtilityForDecisionVariable(variable);
		}
		return individualProbabilityOrUtility;
	}

	/**
	 * @param variable. <code>Variable</code>
	 * @return <code>TablePotential</code>
	 */
	private TablePotential getIndividualProbabilityOrUtilityForChanceVariable(Variable variable) {

		TablePotential individualProbabilityOrUtility = null;

		List<Potential> potentialsVariable = probNet.getPotentials(variable);
		List<TablePotential> chancePotentials = new ArrayList<TablePotential>();
		List<TablePotential> utilityPotentials = new ArrayList<TablePotential>();
		List<Variable> variablesOfInterest = new ArrayList<Variable>(1);
		variablesOfInterest.add(variable);
		classifyOnChanceAndUtilityPotentials(potentialsVariable, chancePotentials, utilityPotentials);

		boolean thereAreUtilitiesThatDependOnVariable = utilityPotentials.size() > 0;
		if (thereAreUtilitiesThatDependOnVariable) { // Utility potentials and maybe chance potentials.

			TablePotential conditionedProbability = DiscretePotentialOperations.divide(
					DiscretePotentialOperations.multiply(chancePotentials), 
					DiscretePotentialOperations.multiplyAndMarginalize(chancePotentials, variablesOfInterest));
			
			TablePotential sumOfUtilities = DiscretePotentialOperations.sum(utilityPotentials);
			
			List<TablePotential> utilityAndConditionedProbability = new ArrayList<TablePotential>(2);
			utilityAndConditionedProbability.add(sumOfUtilities);
			utilityAndConditionedProbability.add(conditionedProbability);
			
			individualProbabilityOrUtility = DiscretePotentialOperations.multiplyAndMarginalize(
					utilityAndConditionedProbability, 
					variablesOfInterest);
			individualProbabilityOrUtility.setUtilityVariable(variable);

		} else { // Only chance potentials.
			
			List<Variable> variablesToEliminate = probNet.getVariables();
			variablesToEliminate.remove(variable);
			List<Variable> variablesToKeep = new ArrayList<Variable>(1);
			variablesToKeep.add(variable);
			individualProbabilityOrUtility = DiscretePotentialOperations.multiplyAndMarginalize(
					chancePotentials, 
					variablesToKeep,
					variablesToEliminate);
		}
		
		return individualProbabilityOrUtility;
	}

	// TODO
//	private TablePotential getIndividualUtilityForDecisionVariable(Variable variable) {
//
//		TablePotential individualProbabilityOrUtility = null;
//
//		List<Potential> potentialsVariable = probNet.getPotentials(variable);
//		List<TablePotential> chancePotentials = new ArrayList<TablePotential>();
//		List<TablePotential> utilityPotentials = new ArrayList<TablePotential>();
//		List<Variable> variablesOfInterest = new ArrayList<Variable>(1);
//		variablesOfInterest.add(variable);
//		classifyOnChanceAndUtilityPotentials(potentialsVariable, chancePotentials, utilityPotentials);
//
//		TablePotential proyectedProbability = DiscretePotentialOperations.multiplyAndMarginalize(
//				chancePotentials, variablesOfInterest);
//		
//		TablePotential sumOfUtilities = DiscretePotentialOperations.sum(utilityPotentials);
//		
//		TablePotential maximizedUtility = DiscretePotentialOperations.
//		
//		
//		
//		List<Variable> variablesToKeep = new ArrayList<Variable>();
//		variablesToKeep.add(variable);
//		
//		List<Variable> variablesToEliminate = new ArrayList<Variable>();
//		variablesToEliminate.addAll(probNet.getVariables());
//		variablesToEliminate.remove(variable);
//		
//		List<Potential> potentialsVariable = probNet.getPotentials(variable);
//		List<TablePotential> tablePotentialsVariables = new ArrayList<TablePotential>(potentialsVariable.size());
//		for (Potential potential : potentialsVariable) {
//			if (potential.isUtility()) {
//				tablePotentialsVariables.add((TablePotential)potential);
//			}
//		}
//		
//		return DiscretePotentialOperations.marginalize(
//					DiscretePotentialOperations.sum(tablePotentialsVariables), 
//					variablesToKeep);
//	}

	private void classifyOnChanceAndUtilityPotentials(
			List<Potential> potentialsVariable,
			List<TablePotential> chancePotentials, 
			List<TablePotential> utilityPotentials) {
		for (Potential potential : potentialsVariable) {
			if (potential.isUtility()) {
				utilityPotentials.add((TablePotential)potential);
			} else {
				chancePotentials.add((TablePotential)potential);
			}
		}
	}

	public HashMap<Variable, TablePotential> getProbsAndUtilities(
			List<Variable> variablesOfInterest)
					throws IncompatibleEvidenceException, UnexpectedInferenceException {
		HashMap<Variable, TablePotential> probsAndUtilities = new HashMap<Variable, TablePotential>();
		
		for (Variable variable : variablesOfInterest) {
			probsAndUtilities.put(variable, getIndividualProbabilityOrUtility(variable));
		}
		return probsAndUtilities;
	}

	public TablePotential getJointProbability(List<Variable> variables)
			throws IncompatibleEvidenceException, UnexpectedInferenceException {
		if (!hasBeenEvaluated) {
			performVariableElimination();
		}
		
		// Get the conditional probability potentials
		List<TablePotential> conditionalProbabilityPotentials = new ArrayList<TablePotential>();
		for (Potential potential : probNet.getPotentialsByRole(PotentialRole.CONDITIONAL_PROBABILITY)) {
			conditionalProbabilityPotentials.add((TablePotential)potential);
		}

		TablePotential joinProbability = null;
		try {
			joinProbability = (TablePotential) PotentialOperations.multiplyAndMarginalize(
					conditionalProbabilityPotentials, new ArrayList<Variable>(variables));
		} catch (PotentialOperationException e) {
			throw new UnexpectedInferenceException(e.getMessage());
		}
		return joinProbability;
	}

	/**
	 * When the variable is a decision, adds its policy to <code>optimalStrategy</code>.
	 * @param edit. <code>CRemoveVariableEdit</code>
	 * @param variableToDelete. <code>Variable</code>
	 * @param nodeType. <code>NodeType</code>
	 */
	private void updateStategy(CRemoveVariableEdit edit, Variable variableToDelete, NodeType nodeType) {
        if (nodeType == NodeType.DECISION) { 
    		optimalStrategy.put(variableToDelete, edit.getPolicy());
        }        	
	}

    /**
     * Ensures that heuristic is not <code>null</code>. If the list of variables to eliminate is <code>null</code>, 
     * creates an empty list.
     * @param variablesToEliminate.  <code>ArrayList</code> of  <code>ArrayList</code> of  <code>Variable</code>
     * @param heuristic. <code>EliminationHeuristic</code>
     * @throws NotEvaluableNetworkException
     */
    private void checkConditionsToBegin(
			List<List<Variable>> variablesToEliminate,
			EliminationHeuristic heuristic) 
					throws NotEvaluableNetworkException {
    	
        if (variablesToEliminate == null) { // The list can be empty
        	variablesToEliminate = new ArrayList<List<Variable>>();
        	variablesToEliminate.add(new ArrayList<Variable>());
        }
        
        if (heuristic == null) {
        	throw new NotEvaluableNetworkException("No heuristic defined.");
        }
	}

	private void setLastUtilityAndUpdateWithConstantUtilitiesIfNecessary(
			CRemoveVariableEdit edit) {
		
		lastUtility = edit.getLastUtility();
		
		Collection<TablePotential> constantPotentials = probNet.getConstantPotentials();
		if (!isBiCriteria && lastUtility != null && lastUtility.values.length == 1 && constantPotentials != null) {
			// lastUtility is the sum of the constant utility potentials. 
			// Instead of calling the method to sum potentials, in this particular case we can do faster in the following way:
			lastUtility = new TablePotential(null, PotentialRole.UTILITY); 
			for (TablePotential constantPotential : constantPotentials) {
				if (constantPotential.isUtility()) {
					lastUtility.values[0] += constantPotential.values[0];
				}
			}
		}
	}

	private void createCEDataStructures() throws NotEvaluableNetworkException {
		
		// Prepare network. It needs two utilities: cost and effectiveness. Otherwise the network is not evaluable.
		probNet = CEPotentialOperation.getCostEffectivenessNetwork(probNet);
			
		// Now the probNet (attribute) is the influence diagram.
		try {
			probNet = CreatePotentialUtility.getInitializedID(probNet,lambdaMin, lambdaMax);
		} catch (CostEffectivenessException e) {
			throw new NotEvaluableNetworkException(e.getMessage());
		}
		optimalStrategy = new HashMap<Variable, TablePotential>();
	}

}