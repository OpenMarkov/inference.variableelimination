/*
* Copyright 2011 CISIAD, UNED, Spain
*
* Licensed under the European Union Public Licence, version 1.1 (EUPL)
*
* Unless required by applicable law, this code is distributed
* on an "AS IS" basis, WITHOUT WARRANTIES OF ANY KIND.
*/

package org.openmarkov.inference.variableElimination;


import java.util.ArrayList;
import java.util.Hashtable;
import org.openmarkov.core.exception.NodeNotFoundException;
import org.openmarkov.core.exception.NotEnoughMemoryException;
import org.openmarkov.core.inference.Strategy;
import org.openmarkov.core.model.graph.Node;
import org.openmarkov.core.inference.Choice;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.ProbNode;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.GTablePotential;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.PotentialType;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
import org.openmarkov.core.exception.ProbNodeNotFoundException;
import org.openmarkov.inference.heuristic.simpleElimination.SimpleElimination;

public class BasicOperations {

	/**
	 * The source probNet
	 */
	//private static ProbNet sourceProbNet;
	
	private static Potential getUtilityFunction(ProbNode utilityProbNode) throws NotEnoughMemoryException{
		ProbNode probNode;
		Potential newPotential;
		Hashtable hashtable = new Hashtable();
		if (!isSuperValueNode(utilityProbNode.getVariable(), utilityProbNode.getProbNet())){
			newPotential = utilityProbNode.getPotentials().get(0);
		}else{
			for (Node node:utilityProbNode.getNode().getParents() ){
				 probNode = (ProbNode) node.getObject();
				 hashtable.put(probNode, getUtilityFunction( probNode ));
			}
			ArrayList<Potential> potentials = new ArrayList<Potential>(hashtable.values());
			
			if ( utilityProbNode.getPotentials().get(0).getPotentialType() == PotentialType.SUM ){
				newPotential = DiscretePotentialOperations.sum(potentials);
			}else{
				newPotential = DiscretePotentialOperations.multiply(potentials);
			}
			newPotential.setUtilityVariable(utilityProbNode.getVariable());
		}
		return newPotential;
	}
	
	/**
	 * @param sourceProbNet
	 * @param keepComponents
	 * @return A copy of the probNet by removing super-value nodes
	 * @throws NotEnoughMemoryException
	 * @throws NodeNotFoundException
	 * @throws ProbNodeNotFoundException
	 */
	public static ProbNet removeSuperValueNodes(ProbNet sourceProbNet, boolean keepComponents) throws 
		NotEnoughMemoryException, NodeNotFoundException, ProbNodeNotFoundException {
		ProbNet network = sourceProbNet.copy();
		
		ArrayList<Variable> utilityVariables = network.getVariables(
				NodeType.UTILITY);

		ArrayList<Potential> potentials = new ArrayList<Potential>(0);
		int index = 0;
		for (Variable utilityVariable:utilityVariables){
			potentials.add(getUtilityFunction(network.getProbNode(utilityVariable)));
			if (isSuperValueNode(utilityVariable, network)) {
				Node utilityNode = network.getProbNode(utilityVariable).getNode();
				//remove links between supervalue nodes and  their utility parents
				for (Node parent:utilityNode.getParents()){
					ProbNode probNode = ((ProbNode) parent.getObject() );
					if (probNode.getNodeType() == NodeType.UTILITY ){
						network.removeLink(probNode.getVariable(), utilityVariable, true);
					}
				}
				//add links between of new potential of supervalue nodes 
				Potential potential = potentials.get(index);
				for (Variable variable:potential.getVariables()){
					network.addLink(variable, utilityVariable, true);
				}
				//sets the new potential
				ArrayList <Potential> newPotentials = new ArrayList<Potential> ();
				newPotentials.add(potential);
				network.getProbNode(utilityVariable).setPotentials(newPotentials);
			}
			index++;
		}
		if (!keepComponents){
			for (Variable utilityVariable:utilityVariables){
				ProbNode probNode = network.getProbNode(utilityVariable);
				//removes all utility nodes that have children
				if ( sourceProbNet.getProbNode( 
						sourceProbNet.getVariable(
								utilityVariable.getName()) ).
								getNode().getChildren().size() > 0 ){
					network.removeProbNode(probNode);
				}
			}
		}
		return network;
	}

	/**
	 * Gets if the variable parameter is a supervalue node  
	 * @param utilityVariable the variable to test
	 * @return true if the variable is a supervalue node. False if does not
	 */
	private static boolean isSuperValueNode(Variable utilityVariable, ProbNet probNet) {
		ProbNode utilityProbNode = probNet.getProbNode( utilityVariable );
		Node utilityNode = utilityProbNode.getNode();
		int numOfUtilityParents = 0;
		for (Node parent:utilityNode.getParents()){
			if (( (ProbNode)parent.getObject() ).getNodeType() == NodeType.UTILITY ){
				//if the node has two or more utility parents then is a super value node
				if (( numOfUtilityParents ++) >= 1 ){
				  return true;
				}
			}
		}
		return false;
	}
	
	
	
	/**
	 * @param network
	 * @param strategy
	 * @param keepUtilityNodes
	 * @return A copy of a network, where decision nodes are replaced by chance nodes whose probability tables are provided by the strategy.
	 * If 'keepUtilityNodes' is true then utility nodes are kept in the network (the output would be an influence diagram). Otherwise the output is a Bayesian
	 * network.
	 * @throws NodeNotFoundException 
	 * @throws NotEnoughMemoryException 
	 */
	public static ProbNet constructPolicyNetwork(ProbNet network,Strategy strategy,boolean keepUtilityNodes) throws NodeNotFoundException, NotEnoughMemoryException{
		ProbNet policyNetwork;
		
		policyNetwork = network.copy();
		
		
		//Remove utility nodes if keepUtilityNodes is false
		if (!keepUtilityNodes){
			ArrayList<ProbNode> utilities = policyNetwork.getProbNodes(NodeType.UTILITY);
			for (ProbNode util:utilities){
				policyNetwork.removeProbNode(util);
			}
		}
		
		//Change decision nodes by chance nodes whose probability potential
		//is given by the corresponding policy
		ArrayList<ProbNode> decisions = policyNetwork.getProbNodes(NodeType.DECISION);
		for (ProbNode decision:decisions){
			Variable varDecision = decision.getVariable();
			//Remove decision
			policyNetwork.removeProbNode(decision);
			//Create a chance node for the same variable
			policyNetwork.addVariable(varDecision, NodeType.CHANCE);
			
			//Add the links to the children (chance) of decision node
			ArrayList<Node> childrenOfDecision = network.getProbNode(varDecision).getNode().getChildren();
			ArrayList<ProbNode> probNodesChildrenOfDecision = ProbNet.getProbNodesOfNodes(childrenOfDecision);
			for (ProbNode child:probNodesChildrenOfDecision){
				NodeType type = child.getNodeType();
				if (type == NodeType.CHANCE){
					policyNetwork.addLink(varDecision,child.getVariable(),true);
				}
			}
			
			//Incoming Links for the variable
			ArrayList<Variable> domainPolicy = strategy.getDomainOfPolicy(varDecision);
			for (Variable varInDomain:domainPolicy){
				policyNetwork.addLink(varInDomain,varDecision,true);
			}
			
			//Potential probability for the variable
			ArrayList<Variable> domainPotential = new ArrayList<Variable>();
			domainPotential.add(varDecision);
			domainPotential.addAll(domainPolicy);
			TablePotential tp = new TablePotential(domainPotential,PotentialRole.CONDITIONAL_PROBABILITY);
			GTablePotential<Choice> policy = strategy.getPolicy(varDecision).getPotential();
			int numElemsPolicy = policy.elementTable.size();
			for (int i = 0; i < numElemsPolicy ; i++){
				int[] configurationPolicy = policy.getConfiguration(i);
				int lenghtConfigurationPolicy = configurationPolicy.length;
				int[] configurationTP = new int[lenghtConfigurationPolicy+1];
				
				int[] choices = policy.elementTable.get(i).getValues();
				int choicesLength = choices.length;
				double probabilityChoices = 1.0/choicesLength;
				for (int indexChoice=0;indexChoice<choicesLength;indexChoice++){
					configurationTP[0] = choices[indexChoice];
					for (int j=0; j < lenghtConfigurationPolicy ; j++){
						configurationTP[j+1] = configurationPolicy[j];
					}
					int posConfigurationTP = tp.getPosition(configurationTP);
					tp.values[posConfigurationTP] = probabilityChoices;
			}
			policyNetwork.addPotential(tp);
		}
		
	}
		if (keepUtilityNodes){
			try {
				policyNetwork = removeSuperValueNodes(policyNetwork,true);
			} catch (ProbNodeNotFoundException e) {
				e.printStackTrace();
			}
		}
		return policyNetwork;
	}
	

}
