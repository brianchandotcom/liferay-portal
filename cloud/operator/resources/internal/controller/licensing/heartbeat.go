package licensing

import (
	"context"

	licensingv1alpha1 "github.com/liferay/liferay-portal/cloud/operator/api/licensing/v1alpha1"
	errors "k8s.io/apimachinery/pkg/api/errors"
	metav1 "k8s.io/apimachinery/pkg/apis/meta/v1"
	client "sigs.k8s.io/controller-runtime/pkg/client"
	logf "sigs.k8s.io/controller-runtime/pkg/log"
)

func (liferayEnvironmentReconciler *LiferayEnvironmentReconciler) writeHeartbeats(
	context context.Context,
) {
	logger := logf.FromContext(context)

	liferayEnvironmentList := &licensingv1alpha1.LiferayEnvironmentList{}

	if error := liferayEnvironmentReconciler.List(context, liferayEnvironmentList); error != nil {
		logger.Error(error, "Unable to list the environments to write the heartbeat")

		return
	}

	now := metav1.Now()

	for _, liferayEnvironment := range liferayEnvironmentList.Items {
		patch := client.MergeFrom(liferayEnvironment.DeepCopy())

		liferayEnvironment.Status.ContractVersion = contractVersion
		liferayEnvironment.Status.LastHeartbeatTime = &now

		if error := liferayEnvironmentReconciler.Status().Patch(
			context, &liferayEnvironment, patch,
		); error != nil && !errors.IsNotFound(error) {
			logger.Error(
				error, "Unable to write the heartbeat",
				"liferayEnvironment", liferayEnvironment.Name,
				"namespace", liferayEnvironment.Namespace,
			)
		}
	}
}
