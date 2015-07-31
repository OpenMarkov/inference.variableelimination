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

import org.openmarkov.core.action.PNESupport;
import org.openmarkov.core.exception.CostEffectivenessException;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NormalizeNullVectorException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.UnexpectedInferenceException;
import org.openmarkov.core.exception.WrongCriterionException;
import org.openmarkov.core.inference.MulticriteriaOptions.Type;
import org.openmarkov.core.inference.heuristic.EliminationHeuristic;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.Intervention;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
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
public class VariableEliminationCore {

	// Attributes
	private ProbNet probNet;
	
	private PNESupport pneSupport;
	
	/** Decision variables with their policies. */
	private Map<Variable, TablePotential> optimalStrategy;	
	
    /** In case of decision variables, the last utility is used to update the strategy. */
    private TablePotential lastUtility;
    
    private TablePotential lastProbability;
    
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
     * @throws UnexpectedInferenceException 
     */
    public VariableEliminationCore(
    		ProbNet probNet,
            EliminationHeuristic heuristic) 
            		throws UnexpectedInferenceException {

    	initialize(probNet, heuristic);
		performVariableElimination();
    }

	/**
     * @param probNet. <code>ProbNet</code>
     * @param heuristic. <code>EliminationHeuristic</code>
     * @param variablesToEliminate. <code>List</code> of . <code>Variable</code>s
     * @param lambdaMin. <code>double</code>
     * @param lambdaMax. <code>double</code>
	 * @throws UnexpectedInferenceException 
     */
    public VariableEliminationCore(
    		ProbNet probNet,
            EliminationHeuristic heuristic,
            double lambdaMin,
            double lambdaMax) 
            		throws UnexpectedInferenceException {
    	
    	initialize(probNet, heuristic);
        if (isBiCriteria) {
        	this.lambdaMin = lambdaMin;
        	this.lambdaMax = lambdaMax;
        } else {
        	throw new UnexpectedInferenceException(
        			"The values lambdaMin and lambdaMax have no sense in uni-criteria analysis.");
        }
		performVariableElimination();
    }
    	
	// Methods
    private void performVariableElimination() 
    		throws UnexpectedInferenceException {

    	Variable variableToEliminate;
    	while ((variableToEliminate = heuristic.getVariableToDelete()) != null) {
   			eliminateVariable(variableToEliminate);
    	}
    }

    /**
     * @param variableToDelete
     * @throws UnexpectedInferenceException 
     * @throws NotEvaluableNetworkException 
     */
    private void eliminateVariable(Variable variableToDelete) 
            		throws UnexpectedInferenceException {

        NodeType nodeType = probNet.getNode(variableToDelete).getNodeType();
        CRemoveVariableEdit edit = null;
        
        try {
        	if (nodeType == NodeType.CHANCE) { // Remove chance variable
        		if (isBiCriteria && firstDecisionReached) { // Cost-effectiveness chance variable
        			edit = new CRemoveBCChanceVariable(probNet, variableToDelete);
        		}
        		else { // Uni-criteria chance variable 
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
        		else { // Uni-criteria decision variable 
        			edit = new CRemoveUCDecisionVariableEdit(probNet, variableToDelete);
        		}
        	}

        	pneSupport.doEdit(edit);
        	updateStategy(edit, variableToDelete, nodeType);
        	setLastUtilityAndUpdateWithConstantUtilitiesIfNecessary(edit);

        } catch (DoEditException | NonProjectablePotentialException | 
        		WrongCriterionException | NotEvaluableNetworkException e) {
        	throw new UnexpectedInferenceException(e.getMessage());  
        }
    }
    
    /**
     * @return <code>Map</code> with key = <code>Variable</code> and value = <code>Potential</code>
     * @throws UnexpectedInferenceException
     */
    public Map<? extends Variable, ? extends Potential> getStrategy() {
        return optimalStrategy;
    }

	/**
	 * @return <code>Intervention</code>
	 * @throws IncompatibleEvidenceException
	 * @throws UnexpectedInferenceException
	 */
	public Intervention getIntervention() {
		Intervention[] interventions = lastUtility.interventions;
		return interventions != null ? interventions[0] : null;
	}

	/**
	 * @param decisionVariable
	 * @return The policy of <code>decisionVariable</code>. <code>Potential</code>
	 * @throws IncompatibleEvidenceException
	 * @throws UnexpectedInferenceException
	 */
	public Potential getOptimizedPolicy(Variable decisionVariable) {
		return (Potential)optimalStrategy.get(decisionVariable);
	}

	/**
	 * @return. <code>TablePotential</code>
	 */
	public TablePotential getUtility() {
		// Get utility potentials
		List<TablePotential> potentials = convertToTablePotentials(probNet.getPotentials());
		List<TablePotential> probPotentials = new ArrayList<TablePotential>();
		List<TablePotential> utilityPotentials = new ArrayList<TablePotential>();
		DiscretePotentialOperations.classifyProbAndUtilityPotentials(
				potentials, probPotentials, utilityPotentials);
		
		TablePotential utility = null;
		if (utilityPotentials.size() == 0) {
			utility = lastUtility; // Last not null utility potential
		} else {
			if (isBiCriteria) {
				utility = utilityPotentials.get(0); // There is always only one.
			} else {
				utility = DiscretePotentialOperations.sum(utilityPotentials);
			}
		}
		return utility;
	}

	/**
	 * @param queryVariable
	 * @return A <code>TablePotential</code> whose unique variable is the received variable. 
	 * @throws UnexpectedInferenceException 
	 */
	public TablePotential getProbability() {
		
		// Get probability potentials
		List<TablePotential> potentials = convertToTablePotentials(probNet.getPotentials());
		List<TablePotential> probPotentials = new ArrayList<TablePotential>();
		List<TablePotential> utilityPotentials = new ArrayList<TablePotential>();
		DiscretePotentialOperations.classifyProbAndUtilityPotentials(
				potentials, probPotentials, utilityPotentials);
		
		TablePotential probability = null;
		if (probPotentials.size() == 0) {
			probability = lastProbability; // Last not null probability potential
		} else {
			probability = DiscretePotentialOperations.multiply(probPotentials);
		}
		return probability;
	}

//  TODO Remove when the class is sufficiently stable. 
//	public Map<Variable, TablePotential> getProbabilities(
//			List<Variable> variablesOfInterest)
//					throws IncompatibleEvidenceException, UnexpectedInferenceException {
//		HashMap<Variable, TablePotential> probsAndUtilities = new HashMap<Variable, TablePotential>();
//		
//		for (Variable variable : variablesOfInterest) {
//			probsAndUtilities.put(variable, getProbability(variable));
//		}
//		return probsAndUtilities;
//	}
//
//	public TablePotential getJointProbability(List<Variable> variables)
//			throws IncompatibleEvidenceException, UnexpectedInferenceException {
//		if (!hasBeenEvaluated) {
//			performVariableElimination();
//		}
//		
//		// Get the conditional probability potentials
//		List<TablePotential> conditionalProbabilityPotentials = new ArrayList<TablePotential>();
//		for (Potential potential : probNet.getPotentialsByRole(PotentialRole.CONDITIONAL_PROBABILITY)) {
//			conditionalProbabilityPotentials.add((TablePotential)potential);
//		}
//
//		TablePotential joinProbability = null;
//		try {
//			joinProbability = (TablePotential) PotentialOperations.multiplyAndMarginalize(
//					conditionalProbabilityPotentials, new ArrayList<Variable>(variables));
//		} catch (PotentialOperationException e) {
//			throw new UnexpectedInferenceException(e.getMessage());
//		}
//		return joinProbability;
//	}
//
//	public Map<Variable, TablePotential> getProbabilities()
//			throws IncompatibleEvidenceException, UnexpectedInferenceException {
//
//		performVariableElimination();
//
//		List<Variable> interestVariables = probNet.getVariables();
//		Map<Variable, TablePotential> individualProbabilities = new HashMap<Variable, TablePotential>();
//
//		for (Variable variable : interestVariables) {
//			individualProbabilities.put(variable,
//					getProbability(variable));
//		}
//		return individualProbabilities;
//	}
//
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
	 * @param edit. <code>CRemoveVariableEdit</code>
	 */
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
		TablePotential possibleLastProbability = edit.getLastProbability(); 
		if (possibleLastProbability != null && possibleLastProbability.values.length > 1) {
			lastProbability = edit.getLastProbability();
		}
	}

	/**
	 * Initializes the cost-effectiveness node.
	 * @throws NotEvaluableNetworkException
	 */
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

	/**
	 * @param <code>Collection</code> of <code>Potential</code>s
	 * @return <code>List</code> of <code>TablePotential</code>s
	 */
	private List<TablePotential> convertToTablePotentials(Collection<Potential> potentials) {

		List<TablePotential> tablePotentials = new ArrayList<TablePotential>(potentials.size());
		for (Potential potential : potentials) {
			tablePotentials.add((TablePotential)potential);
		}
		return tablePotentials;
	}

	/**
	 * Common code of the two constructors.
	 * @param probNet
	 * @param heuristic
	 */
	private void initialize(ProbNet probNet, EliminationHeuristic heuristic) {

		this.probNet = probNet;
        this.heuristic = heuristic;
        
        pneSupport = probNet.getPNESupport();
        pneSupport.addUndoableEditListener(heuristic);

        isBiCriteria = this.probNet.getInferenceOptions().getMultiCriteriaOptions().
        		getMulticriteriaType() == Type.COST_EFFECTIVENESS;

        if (isBiCriteria) {
        	lambdaMin = defLambdaMin;
        	lambdaMax = defLambdaMax;
        }

        optimalStrategy = new HashMap<Variable, TablePotential>();
	}

}