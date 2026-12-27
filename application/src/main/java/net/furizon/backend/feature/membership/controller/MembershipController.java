package net.furizon.backend.feature.membership.controller;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.annotation.Nullable;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import net.furizon.backend.feature.membership.dto.AddMembershipCardRequest;
import net.furizon.backend.feature.membership.dto.DeleteMembershipCardRequest;
import net.furizon.backend.feature.membership.dto.GetMembershipCardsResponse;
import net.furizon.backend.feature.membership.dto.PersonalUserInformation;
import net.furizon.backend.feature.membership.dto.SetMembershipCardRegistrationStatusRequest;
import net.furizon.backend.feature.membership.dto.ShouldUpdateInfoResponse;
import net.furizon.backend.feature.membership.usecase.CheckIfUserShouldUpdateInfoUseCase;
import net.furizon.backend.feature.membership.usecase.CreateMembershipUseCase;
import net.furizon.backend.feature.membership.usecase.DeleteMembershipCardUseCase;
import net.furizon.backend.feature.membership.usecase.GenerateApsSignHtmlUseCase;
import net.furizon.backend.feature.membership.usecase.GetPersonalUserInformationUseCase;
import net.furizon.backend.feature.membership.usecase.LoadAllMembershipInfosUseCase;
import net.furizon.backend.feature.membership.usecase.MarkPersonalUserInformationAsUpdatedUseCase;
import net.furizon.backend.feature.membership.usecase.SetCardRegisterStatusUseCase;
import net.furizon.backend.feature.membership.usecase.ShouldSignApsJoinModuleUseCase;
import net.furizon.backend.feature.membership.usecase.UpdatePersonalUserInformationUseCase;
import net.furizon.backend.infrastructure.pretix.service.PretixInformation;
import net.furizon.backend.infrastructure.security.FurizonUser;
import net.furizon.backend.infrastructure.security.annotation.PermissionRequired;
import net.furizon.backend.infrastructure.security.annotation.PermissionRequiredMode;
import net.furizon.backend.infrastructure.security.permissions.Permission;
import net.furizon.backend.infrastructure.usecase.UseCaseExecutor;
import org.jspecify.annotations.NonNull;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequestMapping("/api/v1/membership")
@RequiredArgsConstructor
public class MembershipController {
    private final PretixInformation pretixInformation;

    private final UseCaseExecutor executor;

    @NotNull
    @Operation(summary = "Check if an user has updated his membership card within the last event", description =
        "Every event the user should be prompted to double check if his personal information are still up to date, "
        + "together with a link to the page to change them. The text should also warn the user that his information "
        + "are used for health policy in furizon, so he should be sure they are correct.")
    @GetMapping("/should-update-info")
    public ShouldUpdateInfoResponse shouldUpdateInfo(
            @AuthenticationPrincipal @NotNull final FurizonUser user
    ) {
        boolean res = executor.execute(
                CheckIfUserShouldUpdateInfoUseCase.class,
                new CheckIfUserShouldUpdateInfoUseCase.Input(
                        user,
                        pretixInformation.getCurrentEvent()
                )
        );

        return res ? ShouldUpdateInfoResponse.YES : ShouldUpdateInfoResponse.NO;
    }

    @Operation(summary = "Update the personal user information of the user", description =
        "This method also resets the last event where the personal user information has "
        + "been updated to the current event. Returns `false` if the update has failed")
    @PostMapping("/update-personal-user-information")
    public boolean updateInfo(
            @AuthenticationPrincipal @NotNull final FurizonUser user,
            @NotNull @Valid @RequestBody final PersonalUserInformation personalUserInformation
    ) {
        return executor.execute(
                UpdatePersonalUserInformationUseCase.class,
                new UpdatePersonalUserInformationUseCase.Input(
                    user.getUserId(),
                    personalUserInformation,
                    pretixInformation.getCurrentEvent()
                )
        );
    }

    @Operation(summary = "Update the personal user information of the specified user", description =
        "This method is intended for admin use only. It also mark the information "
        + "as updated for the current event")
    @PermissionRequired(permissions = {Permission.CAN_MANAGE_USER_PUBLIC_INFO})
    @PostMapping("/update-personal-user-information/{userId}")
    public boolean updateInfoOfUser(
            @AuthenticationPrincipal @NotNull final FurizonUser user,
            @PathVariable @Valid @NotNull final Long userId,
            @NotNull @Valid @RequestBody final PersonalUserInformation personalUserInformation
    ) {
        log.info("User {} is updating Personal User information of user {}", user.getUserId(), userId);
        return executor.execute(
                UpdatePersonalUserInformationUseCase.class,
                new UpdatePersonalUserInformationUseCase.Input(
                        userId,
                        personalUserInformation,
                        pretixInformation.getCurrentEvent()
                )
        );
    }

    @Operation(summary = "Gets the personal information about the current logged in user")
    @GetMapping("/get-personal-user-information")
    public PersonalUserInformation getInfo(@AuthenticationPrincipal @NotNull final FurizonUser user) {
        return executor.execute(GetPersonalUserInformationUseCase.class, user);
    }

    @Operation(summary = "Resets the last information event updated", description =
        "Since it's critical to keep the personal user information updated for both "
        + "insurance and legal reasons, each different event we prompt the user to update "
        + "their information, or confirm that everything's still ok. This method is used to confirm "
        + "that the information are ok, and resets the last event where the personal user information "
        + "has been updated to the current event")
    @PostMapping("/mark-personal-user-information-as-updated")
    public boolean markInfoAsUpdated(
        @AuthenticationPrincipal @NotNull final FurizonUser user
    ) {
        return executor.execute(
                MarkPersonalUserInformationAsUpdatedUseCase.class,
                new MarkPersonalUserInformationAsUpdatedUseCase.Input(
                        user.getUserId(),
                        pretixInformation.getCurrentEvent()
                )
        );
    }

    @Operation(summary = "Resets the last information event updated for the specified user", description =
        "This method is intended for admin use only. "
        + "Since it's critical to keep the personal user information updated for both "
        + "insurance and legal reasons, each different event we prompt the user to update "
        + "their information, or confirm that everything's still ok. This method is used to confirm "
        + "that the information are ok, and resets the last event where the personal user information "
        + "has been updated to the current event")
    @PermissionRequired(permissions = {Permission.CAN_MANAGE_USER_PUBLIC_INFO})
    @PostMapping("/mark-personal-user-information-as-updated/{userId}")
    public boolean markInfoAsUpdatedOfUser(
            @AuthenticationPrincipal @NotNull final FurizonUser user,
            @PathVariable @Valid @NotNull final Long userId
    ) {
        log.info("User {} is marking the personal user information of user {} as updated", user.getUserId(), userId);
        return executor.execute(
                MarkPersonalUserInformationAsUpdatedUseCase.class,
                new MarkPersonalUserInformationAsUpdatedUseCase.Input(
                        userId,
                        pretixInformation.getCurrentEvent()
                )
        );
    }



    @Operation(summary = "Add a membership card to an user for the current event", description =
        "Adds a membership card object for the specified user in the current event's year. "
        + "This method should be executed ONLY by a backend admin!!")
    @PermissionRequired(permissions = {Permission.CAN_MANAGE_MEMBERSHIP_CARDS})
    @PostMapping("/add-card")
    public boolean addMembershipCard(
            @NotNull @Valid @RequestBody final AddMembershipCardRequest req,
            @AuthenticationPrincipal @NotNull final FurizonUser user
    ) {
        executor.execute(
            CreateMembershipUseCase.class,
            new CreateMembershipUseCase.Input(
                req,
                user,
                pretixInformation.getCurrentEvent()
            )
        );
        return true;
    }

    @Operation(summary = "Deletes a membership card", description =
            "Deletes the specified membership card. Keep in mind that membership cards "
            + "with still active orders will be recreated automatically next time the backend "
            + "will fetch it from pretix, so the deletions of these kinds of cards is NOT possible "
            + "and will return a `MEMBERSHIP_CARD_ORDER_STILL_LINKED` error. It's NOT possible "
            + "as well the deletion of already registered cards, in this instance the error "
            + "will be `MEMBERSHIP_CARD_WAS_REGISTERED`. If the card has a cardNo assigned to it, "
            + "the deletion is prohibited, and the error will be `MEMBERSHIP_CARD_NUMBER_ALREADY_ASSIGNED`")
    @PermissionRequired(permissions = {Permission.CAN_MANAGE_MEMBERSHIP_CARDS})
    @PostMapping("/delete-card")
    public boolean deleteMembershipCards(
            @NotNull @Valid @RequestBody final DeleteMembershipCardRequest req,
            @AuthenticationPrincipal @NotNull final FurizonUser user
    ) {
        executor.execute(
                DeleteMembershipCardUseCase.class,
                req
        );
        return true;
    }

    @Operation(summary = "Gets a list of membership cards by year", description =
        "Returns a list of membership cards with the full (current) info of the respective user. "
        + "`year` param is optional, if it's not present or it's `< 0` we return the list of membership cards for "
        + "the current event. This method should be executed ONLY by a backend admin!!")
    @PermissionRequired(permissions = {Permission.CAN_MANAGE_MEMBERSHIP_CARDS})
    @GetMapping("/get-cards")
    public GetMembershipCardsResponse getMembershipCards(
            @AuthenticationPrincipal @NotNull final FurizonUser user,
            @Valid @RequestParam("year") @NotNull
            final Short year
    ) {
        return executor.execute(
            LoadAllMembershipInfosUseCase.class,
            new LoadAllMembershipInfosUseCase.Input(
                    year,
                    pretixInformation.getCurrentEvent()
            )
        );
    }

    @Operation(summary = "Sets the registration status of a membership card", description =
        "Membership cards have to be manually register to an external website for being legally valid."
        + "This endpoint should be used by ADMINS only and it's used to mark a membership card as registered "
        + "in the external website or not. Note: Only cards with an assigned number can be set as registered.")
    @PermissionRequired(permissions = {Permission.CAN_MANAGE_MEMBERSHIP_CARDS})
    @PostMapping("/set-membership-card-registration-status")
    public boolean setMembershipCardRegistration(
            @NotNull @Valid @RequestBody final SetMembershipCardRegistrationStatusRequest req,
            @AuthenticationPrincipal @NotNull final FurizonUser user
    ) {
        return executor.execute(
                SetCardRegisterStatusUseCase.class,
                req
        );
    }

    @Operation(summary = "Generates the precompiled module to join the APS", description =
        "To formally join the APS and receive a membership card, an user needs to sign, "
        + "at checkin time, a module containing some personal information. This endpoint "
        + "generates the html of the module which later needs to be printed and signed, containing "
        + "the precompiled personal information. Note that an user needs to sign only one module "
        + "per fiscal year. This method does not check that an user has already signed a module, however "
        + "marks all registred membership cards for the current year of the user as 'signed'. "
        + "The check is done in other endpoints, like the redeem checkin one, or `/should-sign-aps-join-module`. "
        + "This module by default works on the fiscal year of the current event, but an optional `eventId` "
        + "parameter can be supplied for marking the cards of the specified event")
    @PermissionRequired(permissions = {
        Permission.CAN_MANAGE_MEMBERSHIP_CARDS,
        Permission.CAN_PERFORM_CHECKINS,
        Permission.CAN_VIEW_USER
    }, mode = PermissionRequiredMode.ANY)
    @GetMapping("/aps-join-module")
    public ResponseEntity<@NonNull String> generateApsJoinModule(
            @AuthenticationPrincipal @NotNull final FurizonUser user,
            @Valid @NotNull @RequestParam final Long userId,
            @Valid @Nullable @RequestParam final Long eventId
    ) {
        String html = executor.execute(
                GenerateApsSignHtmlUseCase.class,
                new GenerateApsSignHtmlUseCase.Input(
                        userId,
                        eventId,
                        pretixInformation,
                        user
                )
        );
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=generated.html")
                .contentType(MediaType.parseMediaType("text/html; charset=utf-8"))
                .body(html);
    }

    @Operation(summary = "Checks if the user should sign the module to join the APS", description =
        "Check `/aps-join-module` for a better explaination. This method returns a simple boolean "
        + "which states if the user has already signed an APS join module for the fiscal year "
        + "of the current event OR the specified event id.")
    @PermissionRequired(permissions = {
        Permission.CAN_MANAGE_MEMBERSHIP_CARDS,
        Permission.CAN_PERFORM_CHECKINS,
        Permission.CAN_VIEW_USER
    }, mode = PermissionRequiredMode.ANY)
    @GetMapping("/should-sign-aps-join-module")
    public boolean shouldSignApsJoinModule(
            @AuthenticationPrincipal @NotNull final FurizonUser user,
            @Valid @NotNull @RequestParam final Long userId,
            @Valid @Nullable @RequestParam final Long eventId
    ) {
        return executor.execute(
                ShouldSignApsJoinModuleUseCase.class,
                new ShouldSignApsJoinModuleUseCase.Input(
                        userId,
                        eventId,
                        pretixInformation,
                        user
                )
        );
    }
}
