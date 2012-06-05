package org.openmarkov.inference.variableElimination;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;

import org.openmarkov.core.action.CRemoveNodeEdit;
import org.openmarkov.core.exception.CanNotDoEditException;
import org.openmarkov.core.exception.ConstraintViolationException;
import org.openmarkov.core.exception.DoEditException;
import org.openmarkov.core.exception.NoFindingException;
import org.openmarkov.core.exception.NodeNotFoundException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NormalizeNullVectorException;
import org.openmarkov.core.exception.NotEnoughMemoryException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.PotentialOperationException;
import org.openmarkov.core.exception.ProbNodeNotFoundException;
import org.openmarkov.core.exception.WrongCriterionException;
import org.openmarkov.core.exception.WrongGraphStructureException;
import org.openmarkov.core.inference.IncompatibleEvidenceException;
import org.openmarkov.core.inference.InferenceAlgorithm;
import org.openmarkov.core.inference.heuristic.EliminationHeuristic;
import org.openmarkov.core.model.network.MarkovDecisionNetwork;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.ProbNetOperations;
import org.openmarkov.core.model.network.UtilMarkovNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.constraint.PNConstraint;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
import org.openmarkov.core.model.network.type.BayesianNetworkType;
import org.openmarkov.core.model.network.type.NetworkType;
import org.openmarkov.inference.heuristic.canoAndMoral.CanoMoralElimination;
import org.openmarkov.inference.heuristic.simpleElimination.SimpleElimination;
import org.openmarkov.inference.variableElimination.action.CRemoveChanceNodeVEEdit;
import org.openmarkov.inference.variableElimination.action.CRemoveDecisionNodeVEEdit;
import org.openmarkov.inference.variableElimination.action.CRemoveNodeVEEdit;

public class VariableElimination extends InferenceAlgorithm {
	
	/**
	 * @author manolo
	 * Indicates the state of the InferenceAlgorithm object.
	 * INITIALIZED indicates that the network has been edited and is prepared for any
	 * query.
	 * RESOLVED indicates that the policy of every decision in network has
	 * been calculated, and therefore queries about posterior probabilities ande utilities
	 * can be accepted.
	 *
	 */
	public enum InferenceState {
		INITIALIZED,
		RESOLVED
	}
	
	InferenceState inferenceState;
	private HashMap<Variable, TablePotential> strategy;
	private ProbNet auxiliaryNetworkForResolvedState;
	private TablePotential globalUtility;
	
	  /**
     * ProbNet whose structure of super value nodes have been modified to have
     * only ordinary utility nodes. Its utility function is equivalent to
     * 'probNet'
     */
    private ProbNet reducedProbNet;
    
    /** <code>MarkovDecisionNetwork</code> computed for manage efficiently the potentials
    */
   // private MarkovDecisionNetwork  markovDecisionNetwork;
    
	/** Set of network types where the algorithm can be applied. */
	private ArrayList<NetworkType> networkTypesApplicable;
	
	/** Set of additional constraints that the ProbNet must satisfy in conjunction with the constraints
	 * typical of the network types. Its initial value must be null, instead 
	 * of an empty ArrayList<PNCconstraint>, so that
	 * the method getRequiredConstraints of its child classes detect when this
	 * property has not been initialized */
	private ArrayList<PNConstraint> additionalConstraints;
	
	
	private MarkovDecisionNetwork networkForResolution;

	
	

	public void setGlobalUtility(TablePotential globalUtility) {
		this.globalUtility = globalUtility;
	}

	public VariableElimination(ProbNet probNet) throws NotEvaluableNetworkException {
		super(probNet);
		this.probNet = probNet.copy ();
        this.pNESupport = this.probNet.getPNESupport ();
		inferenceState = InferenceState.INITIALIZED;
	}

	@Override
	public boolean isEvaluable(ProbNet probNet) {
		// TODO Auto-generated method stub
		return true;
	}

	@Override
	public HashMap<Variable, TablePotential> getStrategy()
			throws NotEnoughMemoryException, IncompatibleEvidenceException,
			NormalizeNullVectorException {
		auxEvaluate();
		return strategy;
	}
	
	/**
	 * Evaluates the network if it is necessary
	 */
	private void auxEvaluate(){
		switch (inferenceState) {
		case INITIALIZED:
			resolveNetwork();
			constructAuxiliaryNetworkForResolvedState();
			inferenceState = InferenceState.RESOLVED;
			break;
		case RESOLVED:
			break;
	}
	}

	private void constructAuxiliaryNetworkForResolvedState() {
		// TODO This method is in debug phase. We are only considering
		// Bayesian networks
		auxiliaryNetworkForResolvedState = this.probNet.copy();
	}
	
	   /**
     * Creates an heuristic associated to <code>network</code>
     * @param network <code>MarkovDecisionNetwork</code>
     * @return <code>EliminationHeuristic</code>
     */
    private EliminationHeuristic factoryHeuristic (MarkovDecisionNetwork network)
    {
	    ArrayList<ArrayList<Variable>> partialOrder = network.getPartialOrder ();
	    EliminationHeuristic heuristic = new SimpleElimination (network,partialOrder);
	    return heuristic;
    }
	

	private void resolveNetwork() {
	      
	            try {
					reducedProbNet = BasicOperations.removeSuperValueNodes (probNet, false, true);
				} catch (NotEnoughMemoryException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				} catch (NodeNotFoundException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				} catch (ProbNodeNotFoundException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}
	            try {
					networkForResolution = new MarkovDecisionNetwork (reducedProbNet);
				} catch (WrongGraphStructureException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}
	            // addUtilities();
	            EliminationHeuristic heuristic = factoryHeuristic (networkForResolution);
	            ArrayList<Variable> eliminationOrder = new ArrayList<Variable> ();
	            // register the created heuristic as listener
	            pNESupport.addUndoableEditListener (heuristic);
	            Variable variableToDelete = heuristic.getVariableToDelete ();
	            int numVariablesToEliminate = probNet.getChanceAndDecisionVariables ().size ();
	            int numVariablesEliminated = 0;
	            strategy = new HashMap<Variable,TablePotential>();
	            while (variableToDelete != null)
	            {
	                NodeType nodeType = reducedProbNet.getProbNode (variableToDelete).getNodeType ();
	                boolean isLastVariable = (numVariablesEliminated + 1 == numVariablesToEliminate);
	                if (nodeType == NodeType.CHANCE)
	                {
	                    try {
							eliminateChanceVariable (variableToDelete, isLastVariable,networkForResolution);
						} catch (NotEnoughMemoryException e) {
							// TODO Auto-generated catch block
							e.printStackTrace();
						} catch (ConstraintViolationException e) {
							// TODO Auto-generated catch block
							e.printStackTrace();
						} catch (CanNotDoEditException e) {
							// TODO Auto-generated catch block
							e.printStackTrace();
						} catch (DoEditException e) {
							// TODO Auto-generated catch block
							e.printStackTrace();
						} catch (NonProjectablePotentialException e) {
							// TODO Auto-generated catch block
							e.printStackTrace();
						} catch (WrongCriterionException e) {
							// TODO Auto-generated catch block
							e.printStackTrace();
						}
	                }
	                else
	                {
	                    try {
							eliminateDecisionVariable (variableToDelete, isLastVariable,networkForResolution);
						} catch (NotEnoughMemoryException e) {
							// TODO Auto-generated catch block
							e.printStackTrace();
						} catch (ConstraintViolationException e) {
							// TODO Auto-generated catch block
							e.printStackTrace();
						} catch (CanNotDoEditException e) {
							// TODO Auto-generated catch block
							e.printStackTrace();
						} catch (DoEditException e) {
							// TODO Auto-generated catch block
							e.printStackTrace();
						} catch (NonProjectablePotentialException e) {
							// TODO Auto-generated catch block
							e.printStackTrace();
						} catch (WrongCriterionException e) {
							// TODO Auto-generated catch block
							e.printStackTrace();
						}
	                }
	                numVariablesEliminated = numVariablesEliminated + 1;
	                eliminationOrder.add (variableToDelete);
	                variableToDelete = heuristic.getVariableToDelete ();
	            }
	            
	            
	            //** Code under development **/
	           // calculateStrategyFromUtilitiesTable ();
	            //policyNetwork = BasicOperations.constructPolicyNetwork (probNet, getOptimalStrategy (),
	                                                                //    false);
	            //varEliminationIDState = VarEliminationIDStates.EVALUATED;
	          //** End of code under development **/
	            // removes the heuristic from pNESupport
	            //pNESupport.removeUndoableEditListener (heuristic);
		
	}
	
    /**
     * @param variableToDelete <code>Variable</code>
     * @param isLastVariable
     * @throws CanNotDoEditException
     * @throws ConstraintViolationException
     * @throws DoEditException
     * @throws NotEnoughMemoryException
     * @throws WrongCriterionException
     * @throws NonProjectablePotentialException
     */
    private void eliminateChanceVariable (Variable variableToDelete, boolean isLastVariable,ProbNet markovNet)
        throws ConstraintViolationException,
        CanNotDoEditException,
        DoEditException,
        NotEnoughMemoryException,
        NonProjectablePotentialException,
        WrongCriterionException
    {
        CRemoveChanceNodeVEEdit edit = new CRemoveChanceNodeVEEdit (markovNet,
                                                                    variableToDelete, this,
                                                                    isLastVariable);
        //pNESupport.announceEdit (edit);
        pNESupport.doEdit (edit);
        storeGlobalUtilityIfNecessary(isLastVariable,edit);
    }
    

    
    private void storeGlobalUtilityIfNecessary( boolean isLastVariable,CRemoveNodeVEEdit edit) {
		if (isLastVariable){
			setGlobalUtility(edit.getGlobalUtility());
		}
	}

	/**
     * @param variableToDelete <code>Variable</code>
     * @param isLastVariable
     * @throws CanNotDoEditException
     * @throws ConstraintViolationException
     * @throws DoEditException
     * @throws NotEnoughMemoryException
     * @throws WrongCriterionException
     * @throws NonProjectablePotentialException
     */
    private void eliminateChanceVariable (Variable variableToDelete,ProbNet markovNet)
        throws ConstraintViolationException,
        CanNotDoEditException,
        DoEditException,
        NotEnoughMemoryException,
        NonProjectablePotentialException,
        WrongCriterionException
    {
    	eliminateChanceVariable(variableToDelete,false,markovNet);
    }

    /**
     * @param variableToDelete <code>Variable</code>
     * @param isLastVariable
     * @throws CanNotDoEditException
     * @throws ConstraintViolationException
     * @throws DoEditException
     * @throws NotEnoughMemoryException
     * @throws WrongCriterionException
     * @throws NonProjectablePotentialException
     */
    private void eliminateDecisionVariable (Variable variableToDelete, boolean isLastVariable,ProbNet markovNet)
        throws ConstraintViolationException,
        CanNotDoEditException,
        DoEditException,
        NotEnoughMemoryException,
        NonProjectablePotentialException,
        WrongCriterionException
    {
        CRemoveDecisionNodeVEEdit edit = new CRemoveDecisionNodeVEEdit (markovNet,
                                                                        variableToDelete, this,
                                                                        isLastVariable);
        //pNESupport.announceEdit (edit);
        pNESupport.doEdit (edit);
        TablePotential policy = edit.getPolicy();
        if (policy!=null){
        	strategy.put(variableToDelete,policy);
        }
        storeGlobalUtilityIfNecessary(isLastVariable,edit);
    }


	@Override
	public TablePotential getGlobalUtility() throws NotEnoughMemoryException,
			IncompatibleEvidenceException, NormalizeNullVectorException {
		auxEvaluate();
		return globalUtility;
	}

	@Override
	public HashMap<Variable, TablePotential> getProbsAndUtilities()
			throws NotEnoughMemoryException, IncompatibleEvidenceException,
			NormalizeNullVectorException {
		ArrayList<Variable> variablesOfInterest = probNet.getChanceAndDecisionVariables ();
        HashMap<Variable, TablePotential> probs = null;
		try {
			probs = getIndividualProbabilitiesAfterFirstPrune(probNet,variablesOfInterest);
		} catch (DoEditException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (ConstraintViolationException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (CanNotDoEditException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (NotEvaluableNetworkException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (NonProjectablePotentialException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
        return probs;
	}

	@Override
	public HashMap<Variable, TablePotential> getProbsAndUtilities(
			ArrayList<Variable> variablesOfInterest)
			throws NotEnoughMemoryException, IncompatibleEvidenceException,
			NormalizeNullVectorException {
	 	HashMap<Variable, TablePotential> probs = null;
        // Variables of interest not observed
        //TODO implement it by adding unobserved variables to list
        ArrayList<Variable> unobservedVariablesOfInterest = new ArrayList<Variable>(variablesOfInterest);
        unobservedVariablesOfInterest.removeAll (evidence.getVariables ());
        // Prune the nodes that are barren for all the queries
        ProbNet prunedNet = ProbNetOperations.getPruned (probNet, unobservedVariablesOfInterest, evidence);
        
        try {
			probs = getIndividualProbabilitiesAfterFirstPrune (prunedNet, variablesOfInterest);
		} catch (DoEditException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (ConstraintViolationException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (CanNotDoEditException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (NotEvaluableNetworkException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (NonProjectablePotentialException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
        return probs;
	}

	@Override
	public TablePotential getJointProbability(ArrayList<Variable> variables)
			throws NotEnoughMemoryException, IncompatibleEvidenceException,
			NormalizeNullVectorException {
		TablePotential probs = null;
		try {
			probs = getJointProbability(probNet,variables);
		} catch (DoEditException e) {
			e.printStackTrace();
		} catch (ConstraintViolationException e) {
			e.printStackTrace();
		} catch (CanNotDoEditException e) {
			e.printStackTrace();
		} catch (NonProjectablePotentialException e) {
			e.printStackTrace();
		}
		return probs;
	}
	
	 /**
     * @param net
     * @param interestVariables
     * @return The individual probabilities for each interest variable. It assumes that the network
     * has been pruned if the interest variables are not all the variables in the network
     * @throws IncompatibleEvidenceException 
     * @throws NonProjectablePotentialException 
     * @throws NotEvaluableNetworkException 
     * @throws CanNotDoEditException 
     * @throws ConstraintViolationException 
     * @throws DoEditException 
     * @throws NormalizeNullVectorException 
     * @throws NotEnoughMemoryException 
     */
    private HashMap<Variable, TablePotential> getIndividualProbabilitiesAfterFirstPrune(ProbNet net,ArrayList<Variable> interestVariables) throws NotEnoughMemoryException, NormalizeNullVectorException, DoEditException, ConstraintViolationException, CanNotDoEditException, NotEvaluableNetworkException, NonProjectablePotentialException, IncompatibleEvidenceException{
    	
    	HashMap<Variable,TablePotential> individualProbabilities;
    	
    	individualProbabilities = new HashMap<Variable,TablePotential>();
    	for (Variable variable:interestVariables){
    		individualProbabilities.put(variable,getIndividualProbability(net,variable));
    	}
    	return individualProbabilities;
    }
    
    /**
     * It is invoked from getIndividualProbabilities when a prune, common to all
     * the variables of interest, has been perform. This method performs, for
     * each variable of interest, a second pruning. The probabilities of the
     * variables with evidence are also returned by the method. These
     * probabilities can be set from the beginning with value 1.0 for the state
     * of the evidence and 0.0 for the other states
     * @param variablesOfInterest <code>ArrayList</code> of
     *            <code>Variable</code>.
     * @param evidence <code>EvidenceCase</code>.
     * @return the probabilities or each variable in a <code>HashMap</code> with
     *         <code>key = String</code> (variable name) and
     *         <code>value = Potential</code> identified by its name.
     * @throws NormalizeNullVectorException
     * @throws NotEnoughMemoryException
     * @throws CanNotDoEditException
     * @throws ConstraintViolationException
     * @throws DoEditException
     * @throws NotEvaluableNetworkException
     * @throws NonProjectablePotentialException
     * @throws IncompatibleEvidenceException 
     */
    protected TablePotential getIndividualProbability (ProbNet net, Variable variable)
        throws NormalizeNullVectorException,
        NotEnoughMemoryException,
        DoEditException,
        ConstraintViolationException,
        CanNotDoEditException,
        NotEvaluableNetworkException,
        NonProjectablePotentialException,
        IncompatibleEvidenceException
    {
    	TablePotential individualProbability;
    	if (evidence.contains(variable)){
    		ArrayList<Variable> auxPotentialVariables = new ArrayList<Variable> ();
            auxPotentialVariables.add (variable);
            individualProbability = new TablePotential (auxPotentialVariables,
                                                        PotentialRole.CONDITIONAL_PROBABILITY);
            double[] auxValues = new double[variable.getNumStates ()];
            auxValues[evidence.getState (variable)] = 1.0;
            ((TablePotential)individualProbability).setValues (auxValues);
    	}
    	else{
	    	ArrayList<Variable> queryVariable = new ArrayList<Variable> (1);
	        queryVariable.add (variable);
	    	individualProbability = getJointProbability (net, queryVariable);
//	    	individualProbability = 
    	}
        
    	return individualProbability;
    }
    
    /**
     * Prunes the <code>net</code> (which would probably has been pruned before in
     * the case of computation of marginal probabilities). After that, 
     * it projects the evidence in the pruned net and
     * eliminates the variables that does not belong to
     * <code>queryVariables</code> or to the <code>evidence</code> variables.
     * When this finishes the method multiplies the remaining potentials and
     * returns them.
     * @param queryVariables <code>ArrayList</code> of <code>Variable</code>.
     * @param evidence <code>EvidenceCase</code>.
     * @return One potential with the <code>variablesOfInterest</code>
     *         probability table.
     * @throws NotEnoughMemoryException
     * @throws CanNotDoEditException
     * @throws ConstraintViolationException
     * @throws PotentialOperationException
     * @throws DoEditException
     * @throws NonProjectablePotentialException
     * @throws IncompatibleEvidenceException 
     * @throws NormalizeNullVectorException 
     * @throws NoFindingException
     */
    protected TablePotential getJointProbability(ProbNet net, ArrayList<Variable> queryVariables)
        throws NotEnoughMemoryException,
        DoEditException,
        ConstraintViolationException,
        CanNotDoEditException,
        NonProjectablePotentialException,
        IncompatibleEvidenceException,
        NormalizeNullVectorException
    {
        TablePotential jointProbability = null;
        
     // Run a new elimination of variables on a pruned network
        ProbNet prunedProbNet = ProbNetOperations.getPruned (net, queryVariables, evidence);
        // builds a MarkovNet with the TablePotentials obtained when projecting
        // the potentials of the ProbNet according to the evidence
        // potentials have been projected while pruning
        ArrayList<TablePotential> projectedTablePotentials;
        try
        {
            projectedTablePotentials = prunedProbNet.tableProjectPotentials (evidence);
            // TODO Review for Influence Diagrams
            removeConstantPotentials (projectedTablePotentials);
            ProbNet markovNet = UtilMarkovNet.buildMarkovNet (projectedTablePotentials);
            ArrayList<Variable> variablesToEliminate = markovNet.getVariables ();
            variablesToEliminate.removeAll (queryVariables);
            // create an instance of an elimination heuristic
            //TODO Obtain heuristic using annotations
            //TODO Heuristics must be applicable to influence diagrams
            ArrayList<ArrayList<Variable>> varsForHeuristic = new ArrayList<ArrayList<Variable>>();
            varsForHeuristic.add(variablesToEliminate);
            /*EliminationHeuristic heuristic = new SimpleElimination (markovNet,
            		varsForHeuristic);*/
            EliminationHeuristic heuristic = new CanoMoralElimination (markovNet,
            		varsForHeuristic);
            // register the created heuristic as listener
            markovNet.getPNESupport ().addUndoableEditListener (heuristic);

            // eliminate variables
            Variable variableToDelete = heuristic.getVariableToDelete ();
            while (variableToDelete != null)
            {
                eliminateChanceVariable(variableToDelete,markovNet); 
                variableToDelete = heuristic.getVariableToDelete ();
            }
            // removes the heuristic from pNESupport
            markovNet.getPNESupport ().removeUndoableEditListener (heuristic);

            // Remaining potential in markovNet can be a projected potential, so
            // we calculate the join potential using the method multiplyAndEliminate
            // that produces a normal potential with a new table
            ArrayList<Potential> remainingPotentials = markovNet.getPotentials ();
            ArrayList<Variable> emptyList = new ArrayList<Variable> ();
            jointProbability = DiscretePotentialOperations.normalize ((TablePotential) DiscretePotentialOperations.multiplyAndEliminate (remainingPotentials,
                                                                                                                                         emptyList));
        }
        catch (WrongCriterionException e)
        {
            // Unreachable code because Bayesian networks do not have utilities
        }
        return jointProbability;
    }
    
  /*  *//**
     * Gets all the <code>Potential</code>s that contains the variable
     * associated to the <code>nodeToDelete</code>, multiplies them and
     * marginalizes to eliminate that variable.
     * @param variable <code>Variable</code>.
     * @param heuristic <code>EliminationHeuristic</code>.
     * @param markovNet <code>MarkovNet</code>
     * @throws DoEditException
     * @throws CanNotDoEditException
     * @throws ConstraintViolationException
     * @throws NotEnoughMemoryException
     * @throws WrongCriterionException
     * @throws NonProjectablePotentialException
     *//*
    private void removeNode (Variable variable,
                                     ProbNet markovNet)
        throws DoEditException,
        ConstraintViolationException,
        CanNotDoEditException,
        NotEnoughMemoryException,
        NonProjectablePotentialException,
        WrongCriterionException
    {
        CRemoveChanceNodeVEEdit edit = new CRemoveChanceNodeVEEdit (markovNet, variable, this);
        markovNet.doEdit (edit);
    }
    */
    /**
     * Removes constant potentials (only have one value in attribute values)
     * @param projectedTablePotentials
     * @throws IncompatibleEvidenceException 
     */
    // TODO Review for Influence Diagrams
    private void removeConstantPotentials (Collection<TablePotential> projectedTablePotentials)
        throws IncompatibleEvidenceException
    {
        ArrayList<TablePotential> toRemovePotentials = new ArrayList<TablePotential> ();
        for (TablePotential potential : projectedTablePotentials)
        {
            if (potential.values.length == 1)
            {
//                if (potential.values[0] == 0)
//                {
//                    throw new IncompatibleEvidenceException();
//                }
                toRemovePotentials.add (potential);
            }
        }
        for (TablePotential potential : toRemovePotentials)
        {
            projectedTablePotentials.remove (potential);
        }
    }
    
    protected ArrayList<NetworkType> initializeNetworkTypesApplicable ()
    {
        ArrayList<NetworkType> networkTypes;
        networkTypes = new ArrayList<NetworkType> ();
        networkTypes.add (BayesianNetworkType.getUniqueInstance ());
        return networkTypes;
    }



}
