package io.github.mcnaberius.mcmembership.tools;

import io.github.mcnaberius.mcmembership.api.model.MembershipReceipt;
import io.github.mcnaberius.mcmembership.api.model.ReceiptCount;

import java.util.List;
import java.util.function.BinaryOperator;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Writes when and how often titles were given the way a person reads it. */
public final class HistoryText {

    private HistoryText() {
    }

    /**
     * @param counts   how often the account got each title
     * @param receipts the latest times
     * @return the text
     */
    public static String ofAccount(List<ReceiptCount> counts, List<MembershipReceipt> receipts) {
        return text(counts, receipts, ReceiptCount::title, MembershipReceipt::title);
    }

    /**
     * @param counts   how often each account got the title
     * @param receipts the latest times
     * @param names    the name of an account by its type and UUID
     * @return the text
     */
    public static String ofTitle(List<ReceiptCount> counts, List<MembershipReceipt> receipts,
                                 BinaryOperator<String> names) {
        return text(counts, receipts, count -> names.apply(count.accountType(), count.accountUuid()),
                receipt -> names.apply(receipt.accountType(), receipt.accountUuid()));
    }

    private static String text(List<ReceiptCount> counts, List<MembershipReceipt> receipts,
                               Function<ReceiptCount, String> counted, Function<MembershipReceipt, String> received) {
        if (counts.isEmpty()) {
            return "No title was received yet.";
        }
        return "How often:" + counts.stream().map(count -> "\n- " + counted.apply(count) + ": " + times(count))
                        .collect(Collectors.joining())
                + "\nLatest:" + receipts.stream()
                        .map(receipt -> "\n- " + EndTime.date(receipt.receivedAt()) + ": " + received.apply(receipt)
                                + (receipt.givenBy() == null ? "" : " from " + receipt.givenBy()) + ", " + end(receipt))
                        .collect(Collectors.joining());
    }

    private static String times(ReceiptCount count) {
        if (count.times() == 1) {
            return "once, " + EndTime.date(count.lastAt());
        }
        return count.times() + " times, first " + EndTime.date(count.firstAt()) + ", last " + EndTime.date(count.lastAt());
    }

    private static String end(MembershipReceipt receipt) {
        String planned = receipt.endsAt() == null ? "permanent" : "until " + EndTime.date(receipt.endsAt());
        return receipt.endedAt() == null ? planned + ", still held"
                : planned + ", " + receipt.endReason() + " " + EndTime.date(receipt.endedAt());
    }
}
