/*
* Copyright 2011 CISIAD, UNED, Spain
*
* Licensed under the European Union Public Licence, version 1.1 (EUPL)
*
* Unless required by applicable law, this code is distributed
* on an "AS IS" basis, WITHOUT WARRANTIES OF ANY KIND.
*/
package org.openmarkov.inference.variableEliminationDAN;

import static org.junit.Assert.*;

import java.util.Set;

import org.junit.Test;
import org.openmarkov.core.exception.NodeNotFoundException;
import org.openmarkov.core.exception.ProbNodeNotFoundException;
import org.openmarkov.core.inference.InferenceAlgorithmDANTests;
import org.openmarkov.core.model.network.NetsFactory;
import org.openmarkov.core.model.network.ProbNet;

/**
 * @author manolo
 *
 */
public class GSDAGTest {

	
	//@Test
	public void testSkeletonDecideTestDAN() throws NodeNotFoundException, ProbNodeNotFoundException {
		
		//ProbNet dan = NetsFactory.buildDecideTestDAN();
		//ProbNet dan = NetsFactory.buildDiabetesDAN();
		//ProbNet dan = NetsFactory.buildThreePhasesOfTestsDAN();
		//ProbNet dan = NetsFactory.buildTwoPhasesOfTestsDAN(2);
		//ProbNet dan = NetsFactory.buildNTestsDAN(3);
		ProbNet dan = NetsFactory.buildDatingDAN();
	
		//PartialOrderDAN order = new PartialOrderDAN(dan);
		
		//saveToFile(order.toStringForGraphviz(),"/home/manolo/partialorder.dot");
		
		//Skeleton skeleton = new Skeleton(dan,order);
		
		GSDAG gsdag = new GSDAG(dan);
		
		//SkeletonTest.saveToFile(gsdag.toStringForGraphviz(),"/home/manolo/gsdag.dot");
		
	}
	
	
	@Test
	public void testEmtpySinkAndRoot(){
		Set<ProbNet> dans;
		GSDAG auxGSDAG = null;
		
		dans = InferenceAlgorithmDANTests.basicDANBattery();
		try {
			dans.add(NetsFactory.buildDatingDAN());
		} catch (NodeNotFoundException e1) {
			e1.printStackTrace();
		}
		dans.add(NetsFactory.buildReactorDAN());
		dans.add(NetsFactory.buildNTestsDAN(3));
		dans.add(NetsFactory.buildTwoPhasesOfTestsDAN(3));
		dans.add(NetsFactory.buildNTestsDAN(4));
		
		for (ProbNet auxDan:dans){
			try {
				auxGSDAG = new GSDAG(auxDan);
			} catch (NodeNotFoundException | ProbNodeNotFoundException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
			//SkeletonTest.saveToFile(auxGSDAG.toStringForGraphviz(),"/home/manolo/gsdag-"+auxDan.getName()+".dot");
			SkeletonNode sink = auxGSDAG.sink;
			assertTrue(sink.hasEmptyProbNodes());
			Set<SkeletonNode> sinkParents = sink.getParents();
			for (SkeletonNode parentOfSink:sinkParents){
				assertTrue(!parentOfSink.hasEmptyProbNodes());
			}
			SkeletonNode root = auxGSDAG.root;
			assertTrue(root.hasEmptyProbNodes());
			
		}	
	}	
}
