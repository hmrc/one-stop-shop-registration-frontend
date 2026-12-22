/*
 * Copyright 2024 HM Revenue & Customs
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package controllers.actions

import config.FrontendAppConfig
import controllers.revalidation.routes as revalidateRoutes
import controllers.routes
import logging.Logging
import models.core.Match
import models.requests.AuthenticatedDataRequest
import models.{AmendMode, Mode, RejoinMode}
import play.api.mvc.Results.Redirect
import play.api.mvc.{ActionFilter, Result}
import repositories.AuthenticatedUserAnswersRepository
import services.CoreRegistrationValidationService
import services.revalidate.SetActiveTraderResult
import uk.gov.hmrc.http.HeaderCarrier
import uk.gov.hmrc.play.http.HeaderCarrierConverter
import utils.FutureSyntax.FutureOps

import java.time.Clock
import javax.inject.Inject
import scala.concurrent.{ExecutionContext, Future}

class CheckOtherCountryRegistrationFilterImpl @Inject()(
                                                         mode: Option[Mode],
                                                         service: CoreRegistrationValidationService,
                                                         appConfig: FrontendAppConfig,
                                                         clock: Clock,
                                                         revalidateSavedAnswers: Boolean,
                                                         sessionRepository: AuthenticatedUserAnswersRepository
                                                       )(implicit val executionContext: ExecutionContext)
  extends ActionFilter[AuthenticatedDataRequest] with SetActiveTraderResult with Logging {

  override protected def filter[A](request: AuthenticatedDataRequest[A]): Future[Option[Result]] = {

    implicit val hc: HeaderCarrier = HeaderCarrierConverter.fromRequestAndSession(request, request.session)
    implicit val req: AuthenticatedDataRequest[A] = request

    if (appConfig.otherCountryRegistrationValidationEnabled && !mode.contains(AmendMode) || !mode.contains(RejoinMode)) {
      service.searchUkVrn(request.vrn).flatMap {

        case Some(activeMatch) if activeMatch.isActiveTrader(clock) && revalidateSavedAnswers =>
          Some(Redirect(revalidateRoutes.RevalidateAlreadyRegisteredController.onPageLoad())).toFuture

        case Some(activeMatch) if activeMatch.isActiveTrader(clock) =>
          // TODO -> TEST & FAKE
          setActiveTraderResultAndRedirect(
            activeMatch = activeMatch,
            sessionRepository = sessionRepository,
            redirect = routes.AlreadyRegisteredOtherCountryController.onPageLoad(activeMatch.memberState)
          )(request, executionContext).map(Some(_))

        case Some(activeMatch) if activeMatch.isQuarantinedTrader(clock) && revalidateSavedAnswers =>
          Some(Redirect(
            revalidateRoutes.RevalidateQuarantinedTraderController.onPageLoad(activeMatch.getEffectiveDate)
          )).toFuture

        case Some(activeMatch) if activeMatch.isQuarantinedTrader(clock) =>
          Some(Redirect(
            routes.OtherCountryExcludedAndQuarantinedController.onPageLoad(activeMatch.memberState, activeMatch.getEffectiveDate)
          )).toFuture

        case _ => None.toFuture
      }
    } else {
      None.toFuture
    }
  }
}

class CheckOtherCountryRegistrationFilter @Inject()(
                                                     service: CoreRegistrationValidationService,
                                                     appConfig: FrontendAppConfig,
                                                     clock: Clock,
                                                     sessionRepository: AuthenticatedUserAnswersRepository
                                                   )(implicit val executionContext: ExecutionContext) {
  def apply(mode: Option[Mode], revalidateSavedAnswers: Boolean): CheckOtherCountryRegistrationFilterImpl = {
    new CheckOtherCountryRegistrationFilterImpl(mode, service, appConfig, clock, revalidateSavedAnswers, sessionRepository)
  }
}