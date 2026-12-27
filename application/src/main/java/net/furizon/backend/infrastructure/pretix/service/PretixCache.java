package net.furizon.backend.infrastructure.pretix.service;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import net.furizon.backend.feature.pretix.objects.checkins.dto.gadgets.Gadget;
import net.furizon.backend.feature.pretix.objects.product.HotelCapacityPair;
import net.furizon.backend.feature.pretix.objects.product.PretixProductBundle;
import net.furizon.backend.feature.pretix.objects.question.PretixOption;
import net.furizon.backend.feature.pretix.objects.quota.PretixQuota;
import net.furizon.backend.infrastructure.pretix.model.Board;
import net.furizon.backend.infrastructure.pretix.model.ExtraDays;
import net.furizon.backend.infrastructure.pretix.model.QuestionType;
import net.furizon.backend.infrastructure.pretix.model.Sponsorship;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Map;

class PretixCache {

    //Event Struct
    //map id -> price * 100
    @NotNull
    final Cache<@NotNull Long, Long> itemIdToPrice = Caffeine.newBuilder().build();
    //map variation id -> price * 100
    @NotNull
    final Cache<@NotNull Long, Long> variationIdToPrice = Caffeine.newBuilder().build();
    //map variation id -> father item id
    @NotNull
    final Cache<@NotNull Long, Long> variationIdToItem = Caffeine.newBuilder().build();
    //map id -> bundles
    @NotNull
    final Cache<@NotNull Long, List<PretixProductBundle>> itemIdToBundle = Caffeine.newBuilder().build();
    //map id -> quota
    @NotNull
    final Cache<@NotNull Long, List<PretixQuota>> itemIdToQuota = Caffeine.newBuilder().build();
    //map id -> quota
    @NotNull
    final Cache<@NotNull Long, List<PretixQuota>> variationIdToQuota = Caffeine.newBuilder().build();
    //map id -> room names
    @NotNull
    final Cache<@NotNull Long, Map<String, String>> itemIdToNames = Caffeine.newBuilder().build();
    //map id -> room names
    @NotNull
    final Cache<@NotNull Long, Map<String, String>> variationIdToNames = Caffeine.newBuilder().build();
    @NotNull
    final Cache<@NotNull Long, Boolean> isInternalItem = Caffeine.newBuilder().build();
    @NotNull
    final Cache<@NotNull Long, Boolean> isInternalVariation = Caffeine.newBuilder().build();
    @NotNull
    final Cache<@NotNull Long, List<Gadget>> itemIdToGadgets = Caffeine.newBuilder().build();
    @NotNull
    final Cache<@NotNull Long, List<Gadget>> variationIdToGadgets = Caffeine.newBuilder().build();


    //Questions
    @NotNull
    final Cache<@NotNull Long, QuestionType> questionIdToType = Caffeine.newBuilder().build();
    @NotNull
    final Cache<@NotNull Long, String> questionIdToIdentifier = Caffeine.newBuilder().build();
    @NotNull
    final Cache<@NotNull Long, List<PretixOption>> questionIdToOptions = Caffeine.newBuilder().build();

    //Tickets
    @NotNull
    final Cache<@NotNull Long, Integer> dailyIdToDay = Caffeine.newBuilder().build(); //map id -> day idx

    //Sponsors
    @NotNull
    final Cache<@NotNull Long, Sponsorship> sponsorshipIdToType = Caffeine.newBuilder().build();

    //Extra days
    @NotNull
    final Cache<@NotNull Long, ExtraDays> extraDaysIdToDay = Caffeine.newBuilder().build();

    //Rooms
    //map id -> (capacity, hotelName, roomName)
    @NotNull
    final Cache<@NotNull Long, HotelCapacityPair> roomIdToInfo = Caffeine.newBuilder().build();

    //Board
    // map id -> Board type
    @NotNull
    final Cache<@NotNull Long, Board> variationIdToBoard = Caffeine.newBuilder().build();


    public void importCache(@NotNull PretixCache otherCache) {
        //General
        itemIdToPrice.putAll(otherCache.itemIdToPrice.asMap());
        variationIdToPrice.putAll(otherCache.variationIdToPrice.asMap());
        variationIdToItem.putAll(otherCache.variationIdToItem.asMap());
        itemIdToBundle.putAll(otherCache.itemIdToBundle.asMap());
        itemIdToQuota.putAll(otherCache.itemIdToQuota.asMap());
        variationIdToQuota.putAll(otherCache.variationIdToQuota.asMap());
        itemIdToNames.putAll(otherCache.itemIdToNames.asMap());
        variationIdToNames.putAll(otherCache.variationIdToNames.asMap());
        isInternalItem.putAll(otherCache.isInternalItem.asMap());
        isInternalVariation.putAll(otherCache.isInternalVariation.asMap());

        //Questions
        questionIdToType.putAll(otherCache.questionIdToType.asMap());
        questionIdToIdentifier.putAll(otherCache.questionIdToIdentifier.asMap());
        questionIdToOptions.putAll(otherCache.questionIdToOptions.asMap());

        //Tickets
        dailyIdToDay.putAll(otherCache.dailyIdToDay.asMap());

        //Sponsors
        sponsorshipIdToType.putAll(otherCache.sponsorshipIdToType.asMap());

        //Extra days
        extraDaysIdToDay.putAll(otherCache.extraDaysIdToDay.asMap());

        //Rooms
        roomIdToInfo.putAll(otherCache.roomIdToInfo.asMap());

        //Board
        variationIdToBoard.putAll(otherCache.variationIdToBoard.asMap());
    }

    public void invalidate() {
        //General
        itemIdToPrice.invalidateAll();
        variationIdToPrice.invalidateAll();
        variationIdToItem.invalidateAll();
        itemIdToBundle.invalidateAll();
        itemIdToQuota.invalidateAll();
        variationIdToQuota.invalidateAll();
        itemIdToNames.invalidateAll();
        variationIdToNames.invalidateAll();
        isInternalItem.invalidateAll();
        isInternalVariation.invalidateAll();

        //Questions
        questionIdToType.invalidateAll();
        questionIdToIdentifier.invalidateAll();
        questionIdToOptions.invalidateAll();

        //Tickets
        dailyIdToDay.invalidateAll();

        //Sponsors
        sponsorshipIdToType.invalidateAll();

        //Extra days
        extraDaysIdToDay.invalidateAll();

        //Rooms
        roomIdToInfo.invalidateAll();

        //Board
        variationIdToBoard.invalidateAll();
    }
}
