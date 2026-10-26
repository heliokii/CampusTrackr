// Return Path step (1 Reported, 2 Claimed, 3 Approved, 4 Returned) from item and claim status.
export const RETURN_STEPS = ['Reported', 'Claimed', 'Approved', 'Returned']

export function returnStep(itemStatus, claimStatus) {
  if (itemStatus === 'resolved') return 4
  if (claimStatus === 'approved') return 3
  if (itemStatus === 'pending_claim' || claimStatus === 'pending') return 2
  return 1
}

export const STATUS_TEXT = {
  active: 'Waiting for its owner',
  pending_claim: 'Claim pending',
  resolved: 'Returned',
  archived: 'Archived',
}
