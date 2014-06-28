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

import java.util.HashSet;
import java.util.Set;

import org.junit.Test;
import org.openmarkov.core.exception.NodeNotFoundException;
import org.openmarkov.core.inference.InferenceAlgorithmDANTest;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.factory.DANFactory;
import org.openmarkov.core.model.network.factory.NetsFactory;

/**
 * @author manolo
 *
 */
public class GSDAGTest {

	
	//@Test
	public void testSkeletonDecideTestDAN() throws NodeNotFoundException, NodeNotFoundException {
		
		//ProbNet dan = NetsFactory.buildDecideTestDAN();
		//ProbNet dan = NetsFactory.buildDiabetesDAN();
		//ProbNet dan = NetsFactory.buildThreePhasesOfTestsDAN();
		//ProbNet dan = NetsFactory.buildTwoPhasesOfTestsDAN(2);
		//ProbNet dan = NetsFactory.buildNTestsDAN(3);
		ProbNet dan = DANFactory.buildDatingDAN();
	
		GSDAG gsdag = new GSDAG(dan);
		
	}
	
	
	@Test
	public void testEmtpySinkAndRoot(){
		Set<ProbNet> dans;
		GSDAG auxGSDAG = null;
		
		InferenceAlgorithmDANTest danTests = new InferenceAlgorithmDANTest() ;
		
		dans = new HashSet<>();
		try {
			dans.add(DANFactory.buildDatingDAN());
		} catch (NodeNotFoundException e1) {
			e1.printStackTrace();
		}
		dans.add(DANFactory.buildReactorDAN());
		dans.add(DANFactory.buildNTestsDAN(3));
		dans.add(DANFactory.buildTwoPhasesOfTestsDAN(3));
		dans.add(DANFactory.buildNTestsDAN(4));
		
		for (ProbNet auxDan:dans){
			try {
				auxGSDAG = new GSDAG(auxDan);
			} catch (NodeNotFoundException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
			//SkeletonTest.saveToFile(auxGSDAG.toStringForGraphviz(),"/home/manolo/gsdag-"+auxDan.getName()+".dot");
			SkeletonNode sink = auxGSDAG.sink;
			assertTrue(sink.hasEmptyNodes());
			Set<SkeletonNode> sinkParents = sink.getParents();
			for (SkeletonNode parentOfSink:sinkParents){
				assertTrue(!parentOfSink.hasEmptyNodes());
			}
			SkeletonNode root = auxGSDAG.root;
			assertTrue(root.hasEmptyNodes());
			
		}	
	}	
}
