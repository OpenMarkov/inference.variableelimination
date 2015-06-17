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

import org.openmarkov.core.action.CompoundPNEdit;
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
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.MarkovDecisionNetwork;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.ProbNetOperations;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.GTablePotential;
import org.openmarkov.core.model.network.potential.Intervention;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.PotentialOperations;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
import org.openmarkov.inference.heuristic.minimalFillIn.MinimalFillIn;
import org.openmarkov.inference.variableElimination.action.CERemoveChanceVariable;
import org.openmarkov.inference.variableElimination.action.CERemoveDecisionVariable;
import org.openmarkov.inference.variableElimination.action.CRemoveChanceNodeVEEdit;
import org.openmarkov.inference.variableElimination.action.CRemoveDecisionNodeVEEdit;
import org.openmarkov.inference.variableElimination.action.CreatePotentialUtility;
import org.openmarkov.inference.variableElimination.model.CEP;
import org.openmarkov.inference.variableElimination.operation.CEPotentialOperation;


/**
 * Essential variable elimination algorithm for Bayesian networks and influence diagrams.
 * @author marias
 */
public class VariableEliminationCore extends InferenceAlgorithm{

	// Attributes
	/** Decision variables with their policies. */
	private HashMap<Variable, ? extends TablePotential> optimalStrategy;	
	
    private TablePotential globalUtility;
    
    private List<Variable> variablesToEliminate;
    
    private boolean isBiCriteria;
    
    private boolean firstDecisionReached;

	private EliminationHeuristic heuristic;
	
	/** <code>MarkovDecisionNetwork</code> computed from an influence diagram */
	protected MarkovDecisionNetwork markovDecisionNetwork;
	
	/** Minimum threshold by default. */
	protected static final double defLambdaMin = 0.0;
	
	/** Higher threshold by default. */
	protected static final double defLambdaMax = Double.POSITIVE_INFINITY;
	
	/** Minimum threshold applicable to this case. */
	protected double lambdaMin;
	
	/** Higher threshold applicable to this case. */
	protected double lambdaMax;
	
	private boolean hasBeenEvaluated;
	
	private Variable lastDecision;
	
	// TODO Recordar que una CEP no es un TablePotential y la utilidad global puede ser un CEP o un float

    // Constructors
    /**
     * @param probNet
     * @param heuristic
     * @param variablesToEliminate
     * @throws NotEvaluableNetworkException 
     */
    public VariableEliminationCore(
    		ProbNet probNet,
            EliminationHeuristic heuristic,
            List<List<Variable>> variablesToEliminate) 
            		throws NotEvaluableNetworkException {
    	
        super(probNet);

        getListOfVariablesToEliminate(variablesToEliminate);
        
        if (heuristic != null) {
        	this.heuristic = heuristic;
        } else {
        	this.heuristic = new MinimalFillIn(probNet, variablesToEliminate);
        }
        
        pNESupport = this.probNet.getPNESupport();
        pNESupport.addUndoableEditListener(heuristic);

        isBiCriteria = probNet.getInferenceOptions().getMultiCriteriaOptions().
        		getMulticriteriaType() == Type.COST_EFFECTIVENESS;

        if (isBiCriteria) {
        	lambdaMin = defLambdaMin;
        	lambdaMax = defLambdaMax;
        }
        
        CEPotentialOperation.removeSuperValueNodes(this.probNet, isBiCriteria);
        
        optimalStrategy = initializeStrategy();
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
        CompoundPNEdit edit = null;
        
        if (nodeType == NodeType.CHANCE) { // Remove chance variable
        	if (isBiCriteria && firstDecisionReached) { // Cost-effectiveness chance variable
        		edit = new CERemoveChanceVariable(markovDecisionNetwork, variableToDelete);
        	}
        	else { // Unicriteria chance variable 
                edit = new CRemoveChanceNodeVEEdit(markovDecisionNetwork, variableToDelete);        		
        	}
        } else { // Remove decision variable
			lastDecision = variableToDelete;
        	if (isBiCriteria) { // Cost-effectiveness decision variable
        		if (!firstDecisionReached) { // Convert to Cost-effectiveness network
        			firstDecisionReached = true;
        			createCEDataStructures();
        		}
        		edit = new CERemoveDecisionVariable(markovDecisionNetwork, variableToDelete, optimalStrategy);
        	}
        	else { // Unicriteria decision variable 
        		edit = new CRemoveDecisionNodeVEEdit(markovDecisionNetwork, variableToDelete);
        	}
        }

        try {
        	markovDecisionNetwork.getPNESupport().doEdit(edit);
        } catch (DoEditException | NonProjectablePotentialException | WrongCriterionException e) {
            e.printStackTrace();  
        }
    }
    
	/**
	 * @return <code>HashMap</code> of <code>Variable</code> and some type of <code>TablePotential</code>
	 */
	private HashMap<Variable, ? extends TablePotential> initializeStrategy() {
		HashMap<Variable, ? extends TablePotential> strategy;
		if (isBiCriteria) {
			strategy = new HashMap<Variable, GTablePotential<CEP>>();
		} else { 
			strategy = new HashMap<Variable, TablePotential>();
		}
		return strategy;
	}

	private void createCEDataStructures() throws NotEvaluableNetworkException {
		
		// Prepare network. It needs two utilities: cost and effectiveness. Otherwise the network is not evaluable.
		markovDecisionNetwork = CEPotentialOperation.getCostEffectivenessNetwork(markovDecisionNetwork);
			
		// Now the probNet (attribute) is the influence diagram.
		try {
			markovDecisionNetwork = CreatePotentialUtility.getInitializedID(markovDecisionNetwork,lambdaMin, lambdaMax);
		} catch (CostEffectivenessException e) {
			throw new NotEvaluableNetworkException(e.getMessage());
		}
//		markovDecisionNetwork = new MarkovDecisionNetwork(initializedID);
		optimalStrategy = new HashMap<Variable, GTablePotential<CEP>>();
	}
	


    public Map<? extends Variable, ? extends Potential> getStrategy() {
        return optimalStrategy;
    }

    //  This method must be used if the elimination heuristic is received as a .class
//    /**
//     * Creates an <code>EliminationHeuristic</code> object given the <code>Class</code> of an 
//     * elimination heuristic, the <code>probNet</code> and the <code>List</code> of <code>List</code>
//     * of <code>variables</code> in <code>variablesToEliminate</code>
//     * @param heuristicClass. <code>Class</code>
//     * @return <code>EliminationHeuristic</code>
//     */
//    private EliminationHeuristic getEliminationHeuristic(Class heuristicClass) {
//    	EliminationHeuristic eliminationHeuristic = null;
//    	try {
//    		eliminationHeuristic = (EliminationHeuristic)heuristicClass.getConstructor(ProbNet.class, List.class).
//    				newInstance(probNet, variablesToEliminate);
//		} catch (InstantiationException | IllegalAccessException | IllegalArgumentException | InvocationTargetException
//				| NoSuchMethodException | SecurityException e) {
//			e.printStackTrace();
//		}
//    	return eliminationHeuristic;
//    }

	@Override
	public Intervention getOptimalStrategy()
			throws IncompatibleEvidenceException, UnexpectedInferenceException {

		performVariableElimination();
		Intervention[] interventions = globalUtility.interventions;
		return interventions != null ? interventions[0] : null;
	}

	@Override
	public Potential getOptimizedPolicy(Variable decisionVariable)
			throws IncompatibleEvidenceException, UnexpectedInferenceException {

		performVariableElimination();
		return optimalStrategy.get(decisionVariable);
	}

	@Override
	public Potential getExpectedUtilities(Variable decisionVariable)
			throws IncompatibleEvidenceException, UnexpectedInferenceException {

		performVariableElimination();
		return getIndividualProbabilityOrUtility(decisionVariable);
	}

	@Override
	public TablePotential getGlobalUtility()
			throws IncompatibleEvidenceException, UnexpectedInferenceException {

		performVariableElimination();
		return optimalStrategy.get(lastDecision);
	}

	@Override
	public Map<Variable, TablePotential> getProbsAndUtilities()
			throws IncompatibleEvidenceException, UnexpectedInferenceException {

		performVariableElimination();
		
		List<Variable> interestVariables = markovDecisionNetwork.getVariables();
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
	 */
	private TablePotential getIndividualProbabilityOrUtility(Variable variable) {
		
		List<Variable> variablesToKeep = new ArrayList<Variable>();
		variablesToKeep.add(variable);
		
		List<Variable> variablesToEliminate = new ArrayList<Variable>();
		variablesToEliminate.addAll(markovDecisionNetwork.getVariables());
		variablesToEliminate.remove(variable);
		
		List<Potential> potentialsVariable = markovDecisionNetwork.getPotentials(variable);
		List<TablePotential> tablePotentialsVariables = new ArrayList<TablePotential>(potentialsVariable.size());
		for (Potential potential : potentialsVariable) {
			tablePotentialsVariables.add((TablePotential)potential);
		}
		
		return DiscretePotentialOperations.multiplyAndMarginalize(
				tablePotentialsVariables, 
				variablesToKeep,
				variablesToEliminate);
	}

	@Override
	public HashMap<Variable, TablePotential> getProbsAndUtilities(
			List<Variable> variablesOfInterest)
					throws IncompatibleEvidenceException, UnexpectedInferenceException {
		HashMap<Variable, TablePotential> probsAndUtilities = new HashMap<Variable, TablePotential>();
		
		for (Variable variable : variablesOfInterest) {
			probsAndUtilities.put(variable, getIndividualProbabilityOrUtility(variable));
		}
		return probsAndUtilities;
	}

	@Override
	public TablePotential getJointProbability(List<Variable> variables)
			throws IncompatibleEvidenceException, UnexpectedInferenceException {
		if (!hasBeenEvaluated) {
			performVariableElimination();
		}
		
		// Get the conditional probability potentials
		List<TablePotential> conditionalProbabilityPotentials = new ArrayList<TablePotential>();
		for (Potential potential : markovDecisionNetwork.getPotentialsByRole(PotentialRole.CONDITIONAL_PROBABILITY)) {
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
     * @param variables. <code>Collection</code> of <code>Collection</code> of <code>Variable</code>s.
     * @return List of the received variables in a single list.
     */
    private void getListOfVariablesToEliminate(List<List<Variable>> listOfListOfVariablesToEliminate) {
    	this.variablesToEliminate = new ArrayList<Variable>();
    	if (listOfListOfVariablesToEliminate != null) {
    		for (Collection<Variable> list : listOfListOfVariablesToEliminate) {
    			this.variablesToEliminate.addAll(list);
    		}
    	}
    }
    

}