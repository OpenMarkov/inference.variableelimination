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

public class BasicOperations {
	private static ProbNet network;
	
	public static ProbNet obtainCopyByReducingSuperValueNodes(ProbNet probNet,boolean keepComponentsSuperValueNodes){
		network = probNet.copy();
		removeSuperValueNodes();
		return network;
	}
	
	private Potential getUtilityFunction(ProbNode utilityProbNode) throws NotEnoughMemoryException{
		ProbNode probNode;
		Hashtable hashtable = new Hashtable();
		if (!isSuperValueNode(utilityProbNode.getVariable())){
			return utilityProbNode.getPotentials().get(0);
		}else{
			//si no esta calculado
			//if (!potentialHash.contains(utilityProbNode.getVariable())){
			for (Node node:utilityProbNode.getNode().getParents() ){
				 probNode = (ProbNode) node.getObject();
				 hashtable.put(probNode, getUtilityFunction( probNode ));
			}
			ArrayList<Potential> list2 = new ArrayList<Potential>(hashtable.values());
			TablePotential newPotential;
			if ( utilityProbNode.getPotentials().get(0).getPotentialType() == PotentialType.SUM ){
				newPotential = DiscretePotentialOperations.sum(list2);
			}else
				newPotential = DiscretePotentialOperations.multiply(list2);
			
			newPotential.setUtilityVariable(utilityProbNode.getVariable());
			return newPotential;
		}
	
	}
	private void removeSuperValueNodes2() throws NotEnoughMemoryException {
		ArrayList<Variable> utilityVariables = network.getVariables(
				NodeType.UTILITY);
		ArrayList <Node> nodes = new ArrayList<Node>(0);
		
		ArrayList<Potential> potentials = new ArrayList<Potential>(0);
		for (Variable utilityVariable:utilityVariables){ 
			 potentials.add(getUtilityFunction(network.getProbNode(utilityVariable)));
		}
		//
		for ( Potential potentia:potentials ){
			double [] values = ( (TablePotential) potentia).values;
			
			for (int i=0; i< values.length; i++){
				System.out.print(values [i]);
			}
			System.out.println();
			
		}
		
			
	}

	
	private static void removeSuperValueNodes() {
		ArrayList<Variable> utilityVariables = network.getVariables(
				NodeType.UTILITY);
		ArrayList <Node> ancestors;
		// add links between supervalue nodes and the next chance nodes 
		for (Variable utilityVariable:utilityVariables){
			if ( isSuperValueNode( utilityVariable) ){
				ancestors = getChanceAncestors(utilityVariable);
				for (Node ancestor:ancestors){
					try {
						network.addLink( 
								((ProbNode)ancestor.getObject()).getVariable(), 
								utilityVariable, true);
					} catch (NodeNotFoundException e) {
						// TODO Auto-generated catch block
						e.printStackTrace();
					}
				}				
			}
		}
		//remove links between supervalue nodes and  their utility parents
		for (Variable utilityVariable:utilityVariables){
			if (isSuperValueNode(utilityVariable)) {
				Node utilityNode = network.getProbNode(utilityVariable).getNode();
				//ArrayList<Node> parent =  utilityNode.getParents();
 				for (Node parent:utilityNode.getParents()){
					ProbNode probNode = ((ProbNode) parent.getObject() );
					if (probNode.getNodeType() == NodeType.UTILITY ){
						network.removeLink(probNode.getVariable(), utilityVariable, true);
						
					}
				}
			}
		}
		
	}

	private static ArrayList<Node> getChanceAncestors(Variable utilityVariable) {
		ArrayList<Node> ancestors = new ArrayList<Node>(0);
		getChanceAncestors(utilityVariable,ancestors);
		return ancestors;
	}


	/**
	 * This method gets the chance ancestors
	 * @param utilityVariable
	 * @param parents the parents of the utilityVariable
	 */
	private static void getChanceAncestors(Variable utilityVariable, ArrayList<Node> parents) {
		ProbNode utilityProbNode = network.getProbNode( utilityVariable );
		Node utilityNode = utilityProbNode.getNode();
		
		for ( Node parent:utilityNode.getParents() ){
			ProbNode parentProbNode = ((ProbNode)parent.getObject() );
			if ( (parentProbNode.getNodeType() == NodeType.UTILITY) && 
					( isSuperValueNode ( parentProbNode.getVariable() ) )){
				getChanceAncestors(parentProbNode.getVariable(), parents);
			}else if ( parentProbNode.getNodeType() == NodeType.UTILITY) {
				parents.addAll(parent.getParents());
			}else{
				parents.add(parent);
			} 
		}
		
	}
	

	/**
	 * Gets if the variable parameter is a supervalue node  
	 * @param utilityVariable the variable to test
	 * @return true if the variable is a supervalue node. False if does not
	 */
	private static boolean isSuperValueNode(Variable utilityVariable) {
		ProbNode utilityProbNode = network.getProbNode( utilityVariable );
		Node utilityNode = utilityProbNode.getNode();
		int numOfUtilityParents = 0;
		for (Node parent:utilityNode.getParents()){
			if (( (ProbNode)parent.getObject() ).getNodeType() == NodeType.UTILITY ){
				//if the node has two or more utility parents then is a super value node
				if ((numOfUtilityParents ++) >= 2 ) ;
				  return true;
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
		return policyNetwork;
	}
	



}
