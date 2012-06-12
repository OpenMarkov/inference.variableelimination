package org.openmarkov.inference.variableElimination;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;

import org.openmarkov.core.inference.annotation.InferenceAnnotation;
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
import org.openmarkov.core.inference.PartialOrder;
import org.openmarkov.core.inference.heuristic.EliminationHeuristic;
import org.openmarkov.core.model.graph.Node;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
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
import org.openmarkov.core.model.network.type.InfluenceDiagramType;
import org.openmarkov.core.model.network.type.NetworkType;
import org.openmarkov.inference.heuristic.canoAndMoral.CanoMoralElimination;
import org.openmarkov.inference.heuristic.simpleElimination.SimpleElimination;
import org.openmarkov.inference.variableElimination.action.CRemoveChanceNodeVEEdit;
import org.openmarkov.inference.variableElimination.action.CRemoveDecisionNodeVEEdit;
import org.openmarkov.inference.variableElimination.action.CRemoveNodeVEEdit;

import org.openmarkov.core.model.network.ProbNode;

@InferenceAnnotation(name="VariableElimination")
public class VariableElimination extends InferenceAlgorithm {
	
	/**
	 * @author manolo
	 * Indicates the state of the InferenceAlgorithm object.
	 * PRERESOLUTION indicates that the network has been edited and is prepared for any
	 * query.
	 * POSTRESOLUTION indicates that the policy of every decision in network has
	 * been calculated, and therefore queries about posterior probabilities and utilities
	 * are accepted.
	 *
	 */
	public enum InferenceState {
		PRERESOLUTION,
		POSTRESOLUTION
	}
	
	InferenceState inferenceState;
	
	
	
	//** OUTPUTS OF THE RESOLUTION PHASE **//
	private HashMap<Variable, TablePotential> strategy;
	private TablePotential globalUtility;
	
	//** OUTPUTS OF THE PROPAGATION PHASE **//
	//private HashMap<Variable,Potential> probsAndUtilities;
	//private TablePotential auxJointProbability;
	//private Potential expectedUtilities;
	
	
	
	
	
	
	  /**
     * ProbNet whose structure of super value nodes have been modified to have
     * only ordinary utility nodes. Its utility function is equivalent to
     * 'probNet'
     */
   // private ProbNet reducedProbNet;
    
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



	/**
	 *  A copy of the probNet by removing super-value nodes.
	 */
	private ProbNet preResolutionProbNet;
	
	/**
	 *  A network for postResolution phase
	 */
	private ProbNet postResolutionProbNet;
	
	
	//private MarkovDecisionNetwork networkForResolution;


    protected ArrayList<PNConstraint> initializeAdditionalConstraints ()
    {
        return new ArrayList<PNConstraint> ();
    }


    protected ArrayList<NetworkType> initializeNetworkTypesApplicable ()
    {
        ArrayList<NetworkType> networkTypes;
        networkTypes = new ArrayList<NetworkType> ();
        networkTypes.add (BayesianNetworkType.getUniqueInstance ());
        networkTypes.add (InfluenceDiagramType.getUniqueInstance ());
        return networkTypes;
    }
	
	protected final ArrayList<NetworkType> getNetworkTypesApplicable() {
		
		if (networkTypesApplicable==null){
			networkTypesApplicable = initializeNetworkTypesApplicable();
		}
		
		return networkTypesApplicable;
	}
	
	/** This method must be overriden in the child classes */
	protected final Collection<PNConstraint> getAdditionalConstraints(){
			
			if (additionalConstraints==null){
				additionalConstraints = initializeAdditionalConstraints();
			}
			
			return additionalConstraints;
		}

	
	

	@Override
	public boolean isEvaluable(ProbNet probNet) {
		boolean isApplicable;
		
		ArrayList<NetworkType> networkTypes = initializeNetworkTypesApplicable();
		
		isApplicable = false;
		//Check that there is a network type applicable equal to type of probNet
		for (int i=0;(i<networkTypes.size())&&!isApplicable;i++){
			NetworkType auxType = networkTypes.get(i);
			isApplicable = (auxType == probNet.getNetworkType());
		}
		
		//Check that the probNet satisfies the specific constraints of the algorithm
		if (isApplicable){
			ArrayList<PNConstraint> additionalConstraints;
			additionalConstraints = initializeAdditionalConstraints();
			for (int i=0;(i<additionalConstraints.size())&&isApplicable;i++){
				isApplicable = additionalConstraints.get(i).checkProbNet(probNet);
			}
		}
		
		return isApplicable;
	}

	public void setGlobalUtility(TablePotential globalUtility) {
		this.globalUtility = globalUtility;
	}

	public VariableElimination(ProbNet probNet) throws NotEvaluableNetworkException {
		super(probNet);
		this.probNet = probNet.copy ();
        this.pNESupport = this.probNet.getPNESupport ();
        try {
			preResolutionProbNet = BasicOperations.removeSuperValueNodes (probNet, false, true);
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
        initializeEvidences();
        setInferenceStateAndInitializeStructures(InferenceState.PRERESOLUTION);
        
	}

	private void initializeEvidences() {
		// TODO Auto-generated method stub
		setPreResolutionEvidence(new ArrayList<Finding>());
		setPostResolutionEvidence(new ArrayList<Finding>());
	}

	private void setInferenceStateAndInitializeStructures(
			InferenceState state) {
		// TODO Auto-generated method stub
		inferenceState = state;
		switch(state){
		case PRERESOLUTION:
			strategy = new HashMap<Variable,TablePotential>();
			globalUtility = null;
			break;
		case POSTRESOLUTION:
			//probsAndUtilities = new HashMap<Variable,Potential>();
			//jointProbability = null;
			//expectedUtilities = null;
			break;
		}
	}

	

	@Override
	public HashMap<Variable, TablePotential> getStrategy()
			throws NotEnoughMemoryException, IncompatibleEvidenceException,
			NormalizeNullVectorException {
		resolveNetwork();
		return strategy;
	}
	
	
	private ProbNet constructAuxiliaryNetworkForPostResolution() {
		
		ProbNet auxNet=null;
	
		if (hasOnlyChanceNodes(probNet)){
			//In Bayesian networks we do nothing: use the original network
			auxNet = probNet;
		}
		else{
			try {
				auxNet = BasicOperations.removeSuperValueNodes(probNet,true,true);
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
			
			//Change decision nodes by chance nodes whose probability potential
			//is given by the corresponding policy
			ArrayList<ProbNode> decisions = auxNet.getProbNodes(NodeType.DECISION);
			for (ProbNode decision:decisions){
				Variable varDecision = decision.getVariable();
				//Remove decision
				auxNet.removeProbNode(decision);
				//Create a chance node for the same variable
				auxNet.addVariable(varDecision, NodeType.CHANCE);
				
				//Add the links to the children (chance) of decision node
				ArrayList<Node> childrenOfDecision = probNet.getProbNode(varDecision).getNode().getChildren();
				ArrayList<ProbNode> probNodesChildrenOfDecision = ProbNet.getProbNodesOfNodes(childrenOfDecision);
				for (ProbNode child:probNodesChildrenOfDecision){
					NodeType type = child.getNodeType();
					if (type == NodeType.CHANCE){
						try {
							auxNet.addLink(varDecision,child.getVariable(),true);
						} catch (NodeNotFoundException e) {
							e.printStackTrace();
						}
					}
				}
				
				//Incoming Links for the variable
				TablePotential policy = getCurrentPolicy(varDecision);
				ArrayList<Variable> domainPolicy = policy.getVariables();
				domainPolicy.remove(varDecision);
				for (Variable varInDomain:domainPolicy){
					try {
						auxNet.addLink(varInDomain,varDecision,true);
					} catch (NodeNotFoundException e) {
						e.printStackTrace();
					}
				}
				
				//Potential probability for the variable
				auxNet.addPotential(policy);
			}
		}
		return auxNet;
	}
		
	   /**
	 * @param decision
	 * @return the policy existing for the decision. It can be (1) an imposed policy, or (2) a policy calculated
	 * when the network was evaluated.
	 */
	private TablePotential getCurrentPolicy(Variable decision) {
		TablePotential policy;
		policy = this.getImposedPolicy(decision);
		if (policy==null){
			policy = strategy.get(decision);
		}
		return policy;
	}

	private boolean hasOnlyChanceNodes(ProbNet probNet) {
		return (probNet.getVariables().size()==probNet.getVariables(NodeType.CHANCE).size());
	}

	/**
     * Creates an heuristic associated to <code>network</code>
     * @param markovNetworkInference <code>MarkovDecisionNetwork</code>
	 * @param queryVariables 
	 * @param partialOrder2 
	 * @param evidenceVariables 
     * @return <code>EliminationHeuristic</code>
     */
    private EliminationHeuristic factoryHeuristic (ProbNet markovNetworkInference, ArrayList<Variable> queryVariables, ArrayList<Variable> evidenceVariables, PartialOrder partialOrder2)
    {
	    PartialOrder partialOrder = null;
		try {
			partialOrder = new PartialOrder(markovNetworkInference);
		} catch (WrongGraphStructureException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	    ArrayList<ArrayList<Variable>> projectedOrderVariables = partialOrder.projectPartialOrder(queryVariables,evidenceVariables);
	    
	    EliminationHeuristic heuristic = new SimpleElimination (markovNetworkInference,projectedOrderVariables);
	    return heuristic;
    }
    
    /**
     * Creates an heuristic associated to <code>network</code>
     * @param markovNetworkInference <code>MarkovDecisionNetwork</code>
	 * @param queryVariables 
     * @return <code>EliminationHeuristic</code>
     */
   /* private EliminationHeuristic factoryHeuristic (ProbNet markovNetworkInference, ArrayList<Variable> queryVariables, ArrayList<Variable> evidenceVariables,PartialOrder partialOrder)
    {
	    ArrayList<ArrayList<Variable>> projectedOrderVariables = partialOrder.projectPartialOrder(queryVariables,evidenceVariables);
	    
	    EliminationHeuristic heuristic = new SimpleElimination (markovNetworkInference,projectedOrderVariables);
	    return heuristic;
    }*/
	

	private void resolveNetwork() {
	      
	            ProbNet reducedProbNet = null;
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
					//performInference(reducedProbNet,reducedProbNet.getChanceAndDecisionVariables());
	            	performInference(reducedProbNet,new ArrayList<Variable>());
				} catch (NotEnoughMemoryException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				} catch (DoEditException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				} catch (ConstraintViolationException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				} catch (CanNotDoEditException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				} catch (NonProjectablePotentialException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				} catch (IncompatibleEvidenceException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				} catch (NormalizeNullVectorException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}
	            inferenceState = InferenceState.POSTRESOLUTION;
		
	}
	
	
	
	/**
	 * This method has been designed to be used in both phases: resolution and propagation
	 * 
	 * @param network
	 */
	private TablePotential performInference(ProbNet network, ArrayList<Variable> queryVariables)
			throws NotEnoughMemoryException,
		    DoEditException,
		    ConstraintViolationException,
		    CanNotDoEditException,
		    NonProjectablePotentialException,
		    IncompatibleEvidenceException,
		    NormalizeNullVectorException
	{
	      
	     ProbNet markovNetworkInference = null;
	     ProbNet prunedProbNet = null;
	     EvidenceCase evidence;
	     PartialOrder partialOrder;
	     
	     evidence = getEvidence();
	     
	     switch (inferenceState){
	     case PRERESOLUTION:
	    	 //In this case we have an influence diagram, whose prune
	    	 //is not still implemented
	    	 prunedProbNet = network;
	    	 break;
	     case POSTRESOLUTION:
	    	  // Run a new elimination of variables on a pruned network
	    	 prunedProbNet = ProbNetOperations.getPruned (network, queryVariables, evidence);
	    	 break;
	     }
	       
	     // builds a MarkovNet with the TablePotentials obtained when projecting
	     // the potentials of the ProbNet according to the evidence
	     // potentials have been projected while pruning
	     ArrayList<TablePotential> projectedTablePotentials;
	     
	    	 TablePotential auxJointProbability = null;
			try {
				projectedTablePotentials = prunedProbNet.tableProjectPotentials (evidence);
			
			 removeConstantPotentials (projectedTablePotentials);
		     markovNetworkInference = UtilMarkovNet.buildMarkovDecisionNetwork(prunedProbNet,projectedTablePotentials);
			 /*try {
				markovNetworkInference = new MarkovDecisionNetwork(prunedProbNet);
			} catch (WrongGraphStructureException e1) {
				// TODO Auto-generated catch block
				e1.printStackTrace();
			}*/
			 
		     ArrayList<Variable> variablesToEliminate = prunedProbNet.getChanceAndDecisionVariables();
		     variablesToEliminate.removeAll (queryVariables);
		     variablesToEliminate.removeAll(evidence.getVariables());
		     
		     partialOrder = null;
			try {
				partialOrder = new PartialOrder(prunedProbNet);
			} catch (WrongGraphStructureException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
		     EliminationHeuristic heuristic = factoryHeuristic (markovNetworkInference,queryVariables,evidence.getVariables(),partialOrder);
		     ArrayList<Variable> eliminationOrder = new ArrayList<Variable> ();
			
		     // register the created heuristic as listener
		     pNESupport.addUndoableEditListener (heuristic);
		     Variable variableToDelete = heuristic.getVariableToDelete ();
		     int numVariablesToEliminate = probNet.getChanceAndDecisionVariables ().size ()-queryVariables.size();
		     int numVariablesEliminated = 0;
			
		     if (inferenceState == InferenceState.PRERESOLUTION){
					strategy = new HashMap<Variable,TablePotential>();
			 }
		     
	        while (variableToDelete != null)
	        {
	            boolean isLastVariable = (numVariablesEliminated + 1 == numVariablesToEliminate);
	            eliminateVariable(variableToDelete,isLastVariable,markovNetworkInference);
	            numVariablesEliminated = numVariablesEliminated + 1;
	            eliminationOrder.add (variableToDelete);
	            variableToDelete = heuristic.getVariableToDelete ();
	        }
	        
	        // removes the heuristic from pNESupport
	        markovNetworkInference.getPNESupport ().removeUndoableEditListener (heuristic);

	        if (inferenceState == InferenceState.POSTRESOLUTION)
	        {
	            // Remaining potential in markovNet can be a projected potential, so
	            // we calculate the join potential using the method multiplyAndEliminate
	            // that produces a normal potential with a new table
	            ArrayList<Potential> remainingPotentials = markovNetworkInference.getPotentials ();
	            ArrayList<Variable> emptyList = new ArrayList<Variable> ();
	            TablePotential multiplyAndEliminate = (TablePotential) DiscretePotentialOperations.multiplyAndEliminate (remainingPotentials,	    
                                                                                                                                         emptyList);
				auxJointProbability = DiscretePotentialOperations.normalize (multiplyAndEliminate);
	        }
	    	 } catch (WrongCriterionException e1) {
					// TODO Auto-generated catch block
					e1.printStackTrace();
				}
	    return auxJointProbability;
	     
}
		           

	
    private void eliminateVariable(Variable variableToDelete, boolean isLastVariable,
			ProbNet markovNetworkInference) {
        
    	NodeType nodeType;
        
        CRemoveNodeVEEdit edit = null;
        
        nodeType = markovNetworkInference.getProbNode (variableToDelete).getNodeType ();
        
        switch (nodeType){
        case CHANCE:
        	 edit = new CRemoveChanceNodeVEEdit (markovNetworkInference,
                     variableToDelete, this,
                     isLastVariable,inferenceState);
    		break;
        case DECISION:
        	 edit = new CRemoveDecisionNodeVEEdit (markovNetworkInference,
                     variableToDelete, this,
                     isLastVariable,inferenceState);
        	 break;
        }
       	
		//pNESupport.announceEdit (edit);
		try {
			pNESupport.doEdit (edit);
		} catch (NotEnoughMemoryException e) {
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
		if (nodeType==NodeType.DECISION){
			TablePotential policy = edit.getPolicy();
			if (policy!=null){
			strategy.put(variableToDelete,policy);
			}
		}
		storeGlobalUtilityIfNecessary(isLastVariable,edit);
        
    }
        
	private EvidenceCase getEvidence() {
    	ArrayList<Finding> auxFindings;
    	
    	auxFindings = (inferenceState==InferenceState.PRERESOLUTION)?
    			getPreResolutionEvidence():getPostResolutionEvidence();
    	
    	return new EvidenceCase(auxFindings);
    }

	/*public static EvidenceCase constructEvidenceCaseFromListOfFindings(
			ArrayList<Finding> auxFindings) {
		EvidenceCase evidence;
		evidence = new EvidenceCase();
		for (Finding auxFinding: auxFindings){
			try {
				evidence.addFinding(auxFinding);
			} catch (InvalidStateException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			} catch (org.openmarkov.core.exception.IncompatibleEvidenceException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
		}
		return evidence;
	}*/
	
	
	

	/**
     * @param variableToDelete <code>Variable</code>
     * @param isLastVariable
     * @param inferenceState2 
     * @throws CanNotDoEditException
     * @throws ConstraintViolationException
     * @throws DoEditException
     * @throws NotEnoughMemoryException
     * @throws WrongCriterionException
     * @throws NonProjectablePotentialException
     */
    private void eliminateChanceVariable (Variable variableToDelete, boolean isLastVariable,ProbNet markovNet, InferenceState inferenceState2)
        throws ConstraintViolationException,
        CanNotDoEditException,
        DoEditException,
        NotEnoughMemoryException,
        NonProjectablePotentialException,
        WrongCriterionException
    {
        CRemoveChanceNodeVEEdit edit = new CRemoveChanceNodeVEEdit (markovNet,
                                                                    variableToDelete, this,
                                                                    isLastVariable,inferenceState);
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
    private void eliminateChanceVariable (Variable variableToDelete,ProbNet markovNet,InferenceState inferenceState)
        throws ConstraintViolationException,
        CanNotDoEditException,
        DoEditException,
        NotEnoughMemoryException,
        NonProjectablePotentialException,
        WrongCriterionException
    {
    	eliminateChanceVariable(variableToDelete,false,markovNet,inferenceState);
    }

    /**
     * @param variableToDelete <code>Variable</code>
     * @param isLastVariable
     * @param inferenceState2 
     * @throws CanNotDoEditException
     * @throws ConstraintViolationException
     * @throws DoEditException
     * @throws NotEnoughMemoryException
     * @throws WrongCriterionException
     * @throws NonProjectablePotentialException
     */
  /*  private void eliminateDecisionVariable (Variable variableToDelete, boolean isLastVariable,ProbNet markovNet, InferenceState inferenceState2)
        throws ConstraintViolationException,
        CanNotDoEditException,
        DoEditException,
        NotEnoughMemoryException,
        NonProjectablePotentialException,
        WrongCriterionException
    {
        CRemoveDecisionNodeVEEdit edit = new CRemoveDecisionNodeVEEdit (markovNet,
                                                                        variableToDelete, this,
                                                                        isLastVariable,inferenceState);
        //pNESupport.announceEdit (edit);
        pNESupport.doEdit (edit);
        TablePotential policy = edit.getPolicy();
        if (policy!=null){
        	strategy.put(variableToDelete,policy);
        }
        storeGlobalUtilityIfNecessary(isLastVariable,edit);
    }*/


	@Override
	public TablePotential getGlobalUtility() throws NotEnoughMemoryException,
			IncompatibleEvidenceException, NormalizeNullVectorException {
		resolveNetwork();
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
		
		EvidenceCase evidence;
    	
    	evidence = new EvidenceCase(getPostResolutionEvidence());
		
	 	HashMap<Variable, TablePotential> probs = null;
        // Variables of interest not observed
        //TODO implement it by adding unobserved variables to list
        ArrayList<Variable> unobservedVariablesOfInterest = new ArrayList<Variable>(variablesOfInterest);
        unobservedVariablesOfInterest.removeAll (getVariables(getPostResolutionEvidence()));
        // Prune the nodes that are barren for all the queries
        ProbNet prunedNet = ProbNetOperations.getPruned (postResolutionProbNet, unobservedVariablesOfInterest, evidence);
        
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

	
	private ArrayList<Variable> getVariables(ArrayList<Finding> evidence) {
		ArrayList<Variable> variables;
		
		variables = new ArrayList<Variable>();
		for (Finding auxFinding:evidence){
			variables.add(auxFinding.getVariable());
		}
		return variables;
	}

	/**
	 * resolves the network if it has some decision whose policy has to be calculated.
	 * 
	 */
	private void resolveNetworkIfThereAreDecisionsWithoutPolicy() {
		
		boolean thereAreDecWithoutPolicy;
		ArrayList<Variable> decisions = probNet.getVariables(NodeType.DECISION);
		
		thereAreDecWithoutPolicy = false;
		
		for (int i=0;(i<decisions.size())&&!thereAreDecWithoutPolicy;i++){
			thereAreDecWithoutPolicy = !hasImposedPolicy(decisions.get(i));
		}
		
		if (thereAreDecWithoutPolicy){
			resolveNetwork();
		}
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
    	EvidenceCase evidence;
    	
    	evidence = new EvidenceCase(getPostResolutionEvidence());
    	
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
    
  /*  *//**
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
     *//*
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
            EliminationHeuristic heuristic = new SimpleElimination (markovNet,
            		varsForHeuristic);
            EliminationHeuristic heuristic = new CanoMoralElimination (markovNet,
            		varsForHeuristic);
            // register the created heuristic as listener
            markovNet.getPNESupport ().addUndoableEditListener (heuristic);

            // eliminate variables
            Variable variableToDelete = heuristic.getVariableToDelete ();
            while (variableToDelete != null)
            {
                eliminateChanceVariable(variableToDelete,markovNet,inferenceState); 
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
    }*/
    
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
    	
    	if (inferenceState==InferenceState.PRERESOLUTION){
    		resolveNetworkIfThereAreDecisionsWithoutPolicy();
    		setInferenceStateAndInitializeStructures(InferenceState.POSTRESOLUTION);
    		
    	}
       TablePotential jointProbability = performInference(net,queryVariables);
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
    



}
