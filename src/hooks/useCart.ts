import cartApi from "@/api/cartApi";
<<<<<<< HEAD
import useAuth from "@/hooks/useAuth";
import { sumEffectivePrice } from "@/lib/cartPricing";
import { CartItem } from "@/type/cart.type";
=======
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";

export const useCart = () => {
    const queryClient = useQueryClient();
<<<<<<< HEAD
    const { currentUser } = useAuth();
=======
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303

    const cartQuery = useQuery({
        queryKey: ["carts"],
        queryFn: cartApi.getMyCart,
        enabled: !!localStorage.getItem("access_token")
    });

<<<<<<< HEAD
    const cartData: CartItem[] = cartQuery.data?.items ?? [];
=======
    const cartData = cartQuery.data?.items ?? [];
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303

    const addToCartMutation = useMutation({
        mutationFn: (payload: { productId: number; quantity: number }) => cartApi.addToCart(payload),
        onSuccess: () => {
            queryClient.invalidateQueries({ queryKey: ["carts"] });
        }
    });

    const removeItemMutation = useMutation({
        mutationFn: cartApi.removeItem,
        onSuccess: () => {
            queryClient.invalidateQueries({ queryKey: ["carts"] });
        }
    });

<<<<<<< HEAD
    const cartTotal = sumEffectivePrice(cartData, currentUser?.id);
=======
    const cartTotal = cartData.reduce((sum: number, item: any) => sum + item.price * item.quantity, 0);
>>>>>>> 02d5f3c679be822302f0e39e6b88981f0055c303

    return {
        cart: cartData,
        isLoading: cartQuery.isLoading,
        isError: cartQuery.isError,
        removeItem: removeItemMutation.mutate as (ids: number[], options?: any) => void,
        isRemoving: removeItemMutation.isPending,
        addToCart: addToCartMutation.mutateAsync,
        isAdding: addToCartMutation.isPending,
        cartTotal
    };
};
