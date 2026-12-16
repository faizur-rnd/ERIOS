"""
Tests for Phase 19 AI workflows, human approval gates, and RRF hybrid scoring
"""
from app.services.retrieval import compute_rrf_score
from app.services.workflows import run_workflow_graph


def test_rrf_score_prefers_dual_vector_and_fulltext_hits():
    dual_hit = compute_rrf_score(vector_rank=1, keyword_rank=1)
    vector_only = compute_rrf_score(vector_rank=1, keyword_rank=None)
    keyword_only = compute_rrf_score(vector_rank=None, keyword_rank=2)

    assert dual_hit > vector_only > keyword_only > 0.0


def test_workflow_graph_pauses_at_human_approval_gate_for_operational_proposals():
    state = run_workflow_graph(
        {
            "workflow_type": "INVENTORY_REORDER_ADVISOR",
            "tenant_id": "tenant-1",
            "user_id": "user-1",
            "input_payload": {"sku": "SKU-900", "store_id": "store-1", "recommended_qty": 40},
            "requires_approval": True,
        }
    )

    assert state["status"] == "PENDING_APPROVAL"
    assert len(state["proposed_actions"]) == 1
    assert state["proposed_actions"][0]["classification"] == "AI_RECOMMENDATION"
    assert state["proposed_actions"][0]["executed"] is False
