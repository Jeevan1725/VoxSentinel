# VoxSentinel — Tamil-English Vishing 5-Stage Taxonomy (v1)

## Stage 1 — Authority / Greeting
Definition: Fake identity claim establishing legitimacy.
Tanglish: "Naan SBI security department la irundhu pesuren", "CBI officer from Delhi pesuren"
Entities: organization, officer name, reference/badge number

## Stage 2 — Information Gathering
Definition: Extracting victim identity or account details.
Tanglish: "Account last 4 digits sollunga", "Aadhaar number confirm pannunga"
Entities: account number, Aadhaar, name, DOB

## Stage 3 — Urgency / Fear Creation
Definition: Panic/fear/threat pushing compliance.
Tanglish: "Account block aagidum 10 minutes la", "Arrest warrant issue aagirukku"
Entities: deadline, penalty, arrest, FIR

## Stage 4 — Credential Request
Definition: Request for OTP, PIN, CVV, or credential entry.
Tanglish: "OTP share pannunga", "UPI PIN enter pannunga"
Entities: OTP, PIN, CVV, UPI

## Stage 5 — Money Transfer
Definition: Request to transfer money or pay a fee.
Tanglish: "Transfer to this UPI ID", "Processing fee pay pannunga"
Entities: UPI ID, account number, amount, purpose

## Multi-Label Intents
- Bank/KYC Fraud
- Digital Arrest (Police/CBI)
- UPI Scam
- Job/Lottery Scam
- Tech Support Scam

## Annotation Rules (ICFD-31k adapted)
- ~3-second chunk labels: stage (1–5 or 0=Normal), intent(s), entities, rationale.
- Multi-label overlapping stages allowed; primary = most risky.
- Split train/val/test by speaker and script family.