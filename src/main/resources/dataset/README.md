# QASPER subset for Engineering Copilot

Source: QASPER v0.3, Dasigi et al. (NAACL 2021), https://aclanthology.org/2021.naacl-main.365/
Dataset: https://huggingface.co/datasets/allenai/qasper — CC BY 4.0 (https://creativecommons.org/licenses/by/4.0/).
The source papers are identified by arXiv ID and title; respect their applicable licenses when redistributing.
Changes: selected papers, converted full text to Markdown, normalized whitespace, filtered non-text-supported and unanswerable questions, selected one valid human answer per question and prefixed paper title to retrieval queries.
DEV uses the official validation split; PROD uses the official test split. Both are ingested into the same isolated benchmark database. PROD is a holdout, not a claim of production readiness.
Only ingest corpus/*.md, not JSON or README. Use a dedicated database/index, separate from fictional e-commerce docs. The original evaluator needs adaptation to requiredEvidence; passage matching is not the original official QASPER evaluation metric. Treat selected facts as a narrow gold reference, not exhaustive relevance judgments. QASPER unanswerable cases are intentionally not included because they are paper-scoped, not corpus-wide.
